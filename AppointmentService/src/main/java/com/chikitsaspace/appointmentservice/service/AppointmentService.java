package com.chikitsaspace.appointmentservice.service;

import com.chikitsaspace.appointmentservice.dto.request.AppointmentCancellationRequest;
import com.chikitsaspace.appointmentservice.dto.request.AppointmentRequest;
import com.chikitsaspace.appointmentservice.dto.request.AppointmentStatusRequest;
import com.chikitsaspace.appointmentservice.dto.request.AppointmentUpdateRequest;
import com.chikitsaspace.appointmentservice.dto.request.RescheduleRequest;
import com.chikitsaspace.appointmentservice.dto.request.AvailabilityRequest;
import com.chikitsaspace.appointmentservice.dto.response.AppointmentDetailsResponse;
import com.chikitsaspace.appointmentservice.dto.response.AppointmentResponse;
import com.chikitsaspace.appointmentservice.dto.response.AvailabilityResponse;
import com.chikitsaspace.appointmentservice.entity.DoctorAvailability;
import com.chikitsaspace.appointmentservice.enums.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public interface AppointmentService {
    AppointmentDetailsResponse create(AppointmentRequest request);
    List<AppointmentResponse> search(UUID patientId, UUID doctorId, AppointmentStatus status, LocalDate from, LocalDate to);
    AppointmentDetailsResponse get(UUID id);
    AppointmentDetailsResponse update(UUID id, AppointmentUpdateRequest request);
    AppointmentDetailsResponse cancel(UUID id, AppointmentCancellationRequest request);
    AppointmentDetailsResponse reschedule(UUID id, RescheduleRequest request);
    AppointmentDetailsResponse setStatus(UUID id, AppointmentStatusRequest request);
    List<AppointmentResponse> today();
    AvailabilityResponse addAvailability(AvailabilityRequest request);
    List<AvailabilityResponse> availability(UUID doctorId);
    AvailabilityResponse updateAvailability(UUID id, AvailabilityRequest request);
    void removeAvailability(UUID id);
    List<SlotResponse> slots(UUID doctorId, LocalDate date);
    record SlotResponse(LocalTime startTime, LocalTime endTime) { }
}
