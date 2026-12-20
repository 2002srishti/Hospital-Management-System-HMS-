package com.chikitsaspace.appointmentservice.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.appointmentservice.dto.request.AppointmentStatusRequest;
import com.chikitsaspace.appointmentservice.entity.Appointment;
import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import com.chikitsaspace.appointmentservice.exception.AppointmentConflictException;
import com.chikitsaspace.appointmentservice.mapper.AppointmentMapper;
import com.chikitsaspace.appointmentservice.repository.AppointmentRepository;
import com.chikitsaspace.appointmentservice.repository.DoctorAvailabilityRepository;
import com.chikitsaspace.appointmentservice.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AppointmentStatusTransitionTest {
    @Test
    void pendingAppointmentCannotSkipConfirmation() {
        AppointmentRepository appointments = mock(AppointmentRepository.class);
        UUID id = UUID.randomUUID();
        Appointment appointment = new Appointment();
        appointment.setStatus(AppointmentStatus.PENDING);
        when(appointments.findById(id)).thenReturn(Optional.of(appointment));
        AppointmentServiceImpl service = new AppointmentServiceImpl(appointments,
                mock(DoctorAvailabilityRepository.class), mock(OutboxEventRepository.class),
                mock(AppointmentValidationService.class), mock(AppointmentMapper.class), new ObjectMapper());

        assertThrows(AppointmentConflictException.class,
                () -> service.setStatus(id, new AppointmentStatusRequest(AppointmentStatus.COMPLETED)));
        verify(appointments, never()).save(appointment);
    }
}
