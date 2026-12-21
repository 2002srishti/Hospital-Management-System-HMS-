package com.chikitsaspace.prescriptionservice.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chikitsaspace.prescriptionservice.client.UserServiceClient;
import com.chikitsaspace.prescriptionservice.config.AuthorizationScope;
import com.chikitsaspace.prescriptionservice.config.RolePermissionConfig;
import com.chikitsaspace.prescriptionservice.repository.PrescriptionRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class PrescriptionScopeAuthorizationTest {
    private final UUID doctorId = UUID.randomUUID();
    private final UUID patientId = UUID.randomUUID();
    private final UserServiceClient users = mock(UserServiceClient.class);
    private final PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
    private final PrescriptionScopeAuthorization authorization =
            new PrescriptionScopeAuthorization(permissions(), users, prescriptions);

    @Test
    void doctorCanSearchOnlyPatientPrescriptionsForTheirOwnPatients() {
        when(users.getCurrentUser()).thenReturn(Map.of("id", doctorId));
        when(prescriptions.existsByPatientIdAndDoctorId(patientId, doctorId)).thenReturn(true);
        var doctor = new UsernamePasswordAuthenticationToken(
                "doctor-subject", null, List.of(new SimpleGrantedAuthority("ROLE_DOCTOR")));

        assertTrue(authorization.canSearch(doctor, "PRESCRIPTION_VIEW", patientId, doctorId));

        when(prescriptions.existsByPatientIdAndDoctorId(patientId, doctorId)).thenReturn(false);
        assertFalse(authorization.canSearch(doctor, "PRESCRIPTION_VIEW", patientId, doctorId));
    }

    private RolePermissionConfig permissions() {
        RolePermissionConfig permissions = new RolePermissionConfig();
        permissions.setRoles(Map.of("DOCTOR", Map.of("PRESCRIPTION_VIEW", AuthorizationScope.SELF)));
        return permissions;
    }
}
