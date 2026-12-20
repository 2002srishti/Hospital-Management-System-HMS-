package com.chikitsaspace.appointmentservice.mapper;

import com.chikitsaspace.appointmentservice.dto.response.AppointmentDetailsResponse;
import com.chikitsaspace.appointmentservice.dto.response.AppointmentResponse;
import com.chikitsaspace.appointmentservice.dto.response.AvailabilityResponse;
import com.chikitsaspace.appointmentservice.entity.Appointment;
import com.chikitsaspace.appointmentservice.entity.DoctorAvailability;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {
    public AppointmentResponse toResponse(Appointment a) {
        return new AppointmentResponse(a.getId(), a.getPatientId(), a.getDoctorId(), a.getDepartmentId(),
                a.getAppointmentDate(), a.getStartTime(), a.getEndTime(), a.getAppointmentType(), a.getStatus(), a.getReason());
    }
    public AppointmentDetailsResponse toDetails(Appointment a) {
        return new AppointmentDetailsResponse(a.getId(), a.getPatientId(), a.getDoctorId(), a.getDepartmentId(),
                a.getAppointmentDate(), a.getStartTime(), a.getEndTime(), a.getAppointmentType(), a.getStatus(),
                a.getCancellationReason(), a.getReason(), a.getCreatedAt(), a.getUpdatedAt());
    }
    public AvailabilityResponse toAvailability(DoctorAvailability a) {
        return new AvailabilityResponse(a.getId(), a.getDoctorId(), a.getDayOfWeek(), a.getStartTime(), a.getEndTime(),
                a.getSlotDurationMinutes(), a.getEffectiveFrom(), a.getEffectiveTo(), a.isActive());
    }
}
