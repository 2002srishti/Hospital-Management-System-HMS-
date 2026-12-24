package com.chikitsaspace.authservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.authservice.client.KeycloakClient;
import com.chikitsaspace.authservice.client.UserServiceClient;
import com.chikitsaspace.authservice.enums.AccountStatus;
import com.chikitsaspace.authservice.enums.UserRole;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class AuthServiceImplTest {
    private final KeycloakClient keycloak = mock(KeycloakClient.class);
    private final UserServiceClient userService = mock(UserServiceClient.class);
    private final AuthServiceImpl service = new AuthServiceImpl(keycloak, userService);

    @Test
    void registrationRejectsUnverifiedEmailBeforeChangingIdentity() {
        Jwt jwt = jwt(false);

        assertThrows(IllegalArgumentException.class, () -> service.register(jwt, null));

        verify(keycloak, never()).assignRoles(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anySet());
        verify(userService, never()).provisionUser(org.mockito.ArgumentMatchers.anyMap());
    }

    @Test
    void registrationProvisioningIsIdempotentForAnExistingPatientRole() {
        UUID profileId = UUID.randomUUID();
        when(keycloak.getRoles("kc-patient")).thenReturn(List.of(UserRole.PATIENT));
        when(userService.provisionUser(org.mockito.ArgumentMatchers.anyMap()))
                .thenReturn(Map.of("id", profileId.toString()));

        var response = service.register(jwt(true), null);

        assertEquals(profileId, response.userProfileId());
        assertEquals("ACTIVE", response.status());
        verify(userService).provisionUser(org.mockito.ArgumentMatchers.argThat(request ->
                "PATIENT".equals(request.get("userType")) && "kc-patient".equals(request.get("keycloakUserId"))));
        verify(userService, never()).getCurrentUser(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void unassignedVerifiedIdentityGetsPatientRoleAndProfile() {
        UUID profileId = UUID.randomUUID();
        when(keycloak.getRoles("kc-patient")).thenReturn(List.of());
        when(userService.provisionUser(org.mockito.ArgumentMatchers.anyMap()))
                .thenReturn(Map.of("id", profileId.toString()));

        var response = service.register(jwt(true), null);

        assertEquals(profileId, response.userProfileId());
        verify(keycloak).assignRoles("kc-patient", java.util.Set.of(UserRole.PATIENT));
        verify(userService).provisionUser(org.mockito.ArgumentMatchers.argThat(request ->
                "PATIENT".equals(request.get("userType")) && "kc-patient".equals(request.get("keycloakUserId"))));
    }

    @Test
    void readsRolesAndAccountStatusFromKeycloak() {
        when(keycloak.getUser("kc-user")).thenReturn(Map.of(
                "username", "doctor@example.com",
                "email", "doctor@example.com",
                "firstName", "Doc",
                "lastName", "Tor",
                "enabled", false));
        when(keycloak.getRoles("kc-user")).thenReturn(List.of(UserRole.DOCTOR));

        var response = service.getUser("kc-user");

        assertFalse(response.enabled());
        assertEquals(AccountStatus.INACTIVE, response.accountStatus());
        assertEquals(List.of(UserRole.DOCTOR), response.roles());
    }

    @Test
    void updatesKeycloakAsTheAccountStatusSource() {
        assertEquals(AccountStatus.INACTIVE, service.setEnabled("kc-user", false));

        verify(keycloak).setEnabled("kc-user", false);
    }

    private Jwt jwt(boolean verified) {
        return Jwt.withTokenValue("access-token")
                .header("alg", "none")
                .subject("kc-patient")
                .claim("email", "patient@example.com")
                .claim("email_verified", verified)
                .claim("given_name", "Pat")
                .claim("family_name", "Patient")
                .build();
    }
}
