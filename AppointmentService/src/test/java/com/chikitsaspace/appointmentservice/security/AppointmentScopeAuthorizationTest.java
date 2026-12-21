package com.chikitsaspace.appointmentservice.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chikitsaspace.appointmentservice.client.PatientServiceClient;
import com.chikitsaspace.appointmentservice.config.AuthorizationScope;
import com.chikitsaspace.appointmentservice.config.RolePermissionConfig;
import com.chikitsaspace.appointmentservice.repository.AppointmentRepository;
import com.chikitsaspace.appointmentservice.repository.DoctorAvailabilityRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class AppointmentScopeAuthorizationTest {
    private final UUID doctorId = UUID.randomUUID();
    private final UUID patientId = UUID.randomUUID();
    private final PatientServiceClient users = mock(PatientServiceClient.class);
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final AppointmentScopeAuthorization authorization =
            new AppointmentScopeAuthorization(permissions(), users, appointments, mock(DoctorAvailabilityRepository.class));

    @Test
    void doctorCanAccessOnlyPatientsWithAnAppointmentTogether() {
        when(users.getCurrentUser()).thenReturn(Map.of("id", doctorId));
        when(appointments.existsByPatientIdAndDoctorId(patientId, doctorId)).thenReturn(true);
        var doctor = new UsernamePasswordAuthenticationToken(
                "doctor-subject", null, List.of(new SimpleGrantedAuthority("ROLE_DOCTOR")));

        assertTrue(authorization.canAccessPatient(doctor, "APPOINTMENT_VIEW", patientId));

        when(appointments.existsByPatientIdAndDoctorId(patientId, doctorId)).thenReturn(false);
        assertFalse(authorization.canAccessPatient(doctor, "APPOINTMENT_VIEW", patientId));
    }

    private RolePermissionConfig permissions() {
        RolePermissionConfig permissions = new RolePermissionConfig();
        permissions.setRoles(Map.of("DOCTOR", Map.of("APPOINTMENT_VIEW", AuthorizationScope.SELF)));
        return permissions;
    }
}
