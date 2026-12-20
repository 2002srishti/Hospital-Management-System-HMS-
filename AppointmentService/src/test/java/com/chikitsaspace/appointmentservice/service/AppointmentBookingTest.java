package com.chikitsaspace.appointmentservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.appointmentservice.dto.request.AppointmentRequest;
import com.chikitsaspace.appointmentservice.dto.response.AppointmentDetailsResponse;
import com.chikitsaspace.appointmentservice.entity.Appointment;
import com.chikitsaspace.appointmentservice.entity.DoctorAvailability;
import com.chikitsaspace.appointmentservice.entity.OutboxEvent;
import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import com.chikitsaspace.appointmentservice.enums.AppointmentType;
import com.chikitsaspace.appointmentservice.mapper.AppointmentMapper;
import com.chikitsaspace.appointmentservice.repository.AppointmentRepository;
import com.chikitsaspace.appointmentservice.repository.DoctorAvailabilityRepository;
import com.chikitsaspace.appointmentservice.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AppointmentBookingTest {
    @Test
    void bookingCreatesPendingAppointmentAndOutboxEvent() {
        AppointmentRepository appointments = mock(AppointmentRepository.class);
        DoctorAvailabilityRepository availability = mock(DoctorAvailabilityRepository.class);
        OutboxEventRepository outbox = mock(OutboxEventRepository.class);
        AppointmentMapper mapper = mock(AppointmentMapper.class);
        var service = new AppointmentServiceImpl(appointments, availability, outbox,
                mock(AppointmentValidationService.class), mapper, new ObjectMapper().findAndRegisterModules());

        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        LocalDate date = LocalDate.now().plusDays(7);
        LocalTime start = LocalTime.of(10, 0);
        DoctorAvailability window = new DoctorAvailability();
        window.setStartTime(LocalTime.of(9, 0));
        window.setEndTime(LocalTime.of(12, 0));
        window.setSlotDurationMinutes(30);
        when(availability.findForDateForUpdate(doctorId, date.getDayOfWeek(), date)).thenReturn(List.of(window));
        when(appointments.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(appointments.existsByDoctorIdAndAppointmentDateAndStatusNotAndStartTimeLessThanAndEndTimeGreaterThan(
                doctorId, date, AppointmentStatus.CANCELLED, start.plusMinutes(30), start)).thenReturn(false);
        AppointmentDetailsResponse response = new AppointmentDetailsResponse(null, patientId, doctorId, departmentId,
                date, start, start.plusMinutes(30), AppointmentType.IN_PERSON, AppointmentStatus.PENDING,
                null, "checkup", null, null);
        when(mapper.toDetails(any(Appointment.class))).thenReturn(response);

        AppointmentDetailsResponse actual = service.create(new AppointmentRequest(patientId, doctorId, departmentId,
                date, start, AppointmentType.IN_PERSON, "checkup"));

        assertEquals(AppointmentStatus.PENDING, actual.status());
        ArgumentCaptor<Appointment> appointment = ArgumentCaptor.forClass(Appointment.class);
        verify(appointments).save(appointment.capture());
        assertEquals(start.plusMinutes(30), appointment.getValue().getEndTime());
        assertEquals(AppointmentStatus.PENDING, appointment.getValue().getStatus());
        verify(outbox).save(any(OutboxEvent.class));
    }
}
