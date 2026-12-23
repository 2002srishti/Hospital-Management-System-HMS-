package com.chikitsaspace.appointmentservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chikitsaspace.appointmentservice.client.DoctorServiceClient;
import com.chikitsaspace.appointmentservice.client.PatientServiceClient;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class AppointmentValidationServiceTest {
    private final PatientServiceClient patients = mock(PatientServiceClient.class);
    private final DoctorServiceClient doctors = mock(DoctorServiceClient.class);
    private final AppointmentValidationService service = new AppointmentValidationService(patients, doctors);

    @Test
    void acceptsActivePatientDoctorAndMatchingDepartment() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        when(patients.getPatient(patientId)).thenReturn(Map.of("userType", "PATIENT", "active", true));
        when(doctors.getDoctor(doctorId)).thenReturn(Map.of(
                "userType", "DOCTOR", "active", true, "departmentId", departmentId.toString()));
        when(patients.getDepartment(departmentId)).thenReturn(Map.of("active", true));

        service.validatePeople(patientId, doctorId, departmentId);
    }

    @Test
    void rejectsDoctorAssignedToDifferentDepartment() {
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        when(patients.getPatient(patientId)).thenReturn(Map.of("userType", "PATIENT", "active", true));
        when(doctors.getDoctor(doctorId)).thenReturn(Map.of(
                "userType", "DOCTOR", "active", true, "departmentId", UUID.randomUUID().toString()));
        when(patients.getDepartment(departmentId)).thenReturn(Map.of("active", true));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.validatePeople(patientId, doctorId, departmentId));

        assertEquals(400, exception.getStatusCode().value());
    }
}
