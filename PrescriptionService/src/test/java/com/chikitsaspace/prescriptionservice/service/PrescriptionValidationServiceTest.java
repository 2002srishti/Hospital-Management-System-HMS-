package com.chikitsaspace.prescriptionservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chikitsaspace.prescriptionservice.client.AppointmentServiceClient;
import com.chikitsaspace.prescriptionservice.client.UserServiceClient;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class PrescriptionValidationServiceTest {
    private final UserServiceClient users = mock(UserServiceClient.class);
    private final AppointmentServiceClient appointments = mock(AppointmentServiceClient.class);
    private final PrescriptionValidationService service = new PrescriptionValidationService(users, appointments);

    @Test
    void acceptsMatchingActivePeopleAndConfirmedAppointment() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        when(users.getEligibility(patientId)).thenReturn(Map.of("userType", "PATIENT", "active", true));
        when(users.getEligibility(doctorId)).thenReturn(Map.of("userType", "DOCTOR", "active", true));
        when(appointments.get(appointmentId)).thenReturn(Map.of(
                "patientId", patientId.toString(),
                "doctorId", doctorId.toString(),
                "status", "CONFIRMED"));

        service.validate(patientId, doctorId, appointmentId);
    }

    @Test
    void rejectsAppointmentForDifferentPatientOrDoctor() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        when(users.getEligibility(patientId)).thenReturn(Map.of("userType", "PATIENT", "active", true));
        when(users.getEligibility(doctorId)).thenReturn(Map.of("userType", "DOCTOR", "active", true));
        when(appointments.get(appointmentId)).thenReturn(Map.of(
                "patientId", UUID.randomUUID().toString(),
                "doctorId", doctorId.toString(),
                "status", "CONFIRMED"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validate(patientId, doctorId, appointmentId));

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void rejectsAppointmentsThatAreNotConfirmedOrCompleted() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID appointmentId = UUID.randomUUID();
        when(users.getEligibility(patientId)).thenReturn(Map.of("userType", "PATIENT", "active", true));
        when(users.getEligibility(doctorId)).thenReturn(Map.of("userType", "DOCTOR", "active", true));
        when(appointments.get(appointmentId)).thenReturn(Map.of(
                "patientId", patientId.toString(),
                "doctorId", doctorId.toString(),
                "status", "PENDING"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validate(patientId, doctorId, appointmentId));

        assertEquals(409, exception.getStatusCode().value());
    }
}
