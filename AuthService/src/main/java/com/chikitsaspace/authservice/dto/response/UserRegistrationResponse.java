package com.chikitsaspace.authservice.dto.response;

import java.util.UUID;

public record UserRegistrationResponse(String keycloakUserId, UUID userProfileId,
        String email, String status, String credentialSetup) {
}
