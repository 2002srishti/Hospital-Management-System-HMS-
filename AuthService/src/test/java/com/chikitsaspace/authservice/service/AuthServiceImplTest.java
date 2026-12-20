package com.chikitsaspace.authservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chikitsaspace.authservice.client.KeycloakClient;
import com.chikitsaspace.authservice.client.UserServiceClient;
import com.chikitsaspace.authservice.enums.UserRole;
import com.chikitsaspace.authservice.repository.UserRoleMappingRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class AuthServiceImplTest {
    private final KeycloakClient keycloak = mock(KeycloakClient.class);
    private final UserRoleMappingRepository mappings = mock(UserRoleMappingRepository.class);
    private final UserServiceClient userService = mock(UserServiceClient.class);
    private final AuthServiceImpl service = new AuthServiceImpl(keycloak, mappings, userService);

    @Test
    void registrationRejectsUnverifiedEmailBeforeChangingIdentity() {
        Jwt jwt = jwt(false);

        assertThrows(IllegalArgumentException.class, () -> service.register(jwt, null));

        verify(keycloak, never()).assignRoles(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anySet());
        verify(userService, never()).provisionUser(org.mockito.ArgumentMatchers.anyMap());
    }

    @Test
    void registrationIsIdempotentWhenProfileAlreadyExists() {
        UUID profileId = UUID.randomUUID();
        when(keycloak.getRoles("kc-patient")).thenReturn(List.of(UserRole.PATIENT));
        when(mappings.findByKeycloakUserId("kc-patient")).thenReturn(List.of());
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
        when(mappings.findByKeycloakUserId("kc-patient")).thenReturn(List.of());
        when(userService.provisionUser(org.mockito.ArgumentMatchers.anyMap()))
                .thenReturn(Map.of("id", profileId.toString()));

        var response = service.register(jwt(true), null);

        assertEquals(profileId, response.userProfileId());
        verify(keycloak).assignRoles("kc-patient", java.util.Set.of(UserRole.PATIENT));
        verify(userService).provisionUser(org.mockito.ArgumentMatchers.argThat(request ->
                "PATIENT".equals(request.get("userType")) && "kc-patient".equals(request.get("keycloakUserId"))));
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
