package com.chikitsaspace.userservice.dto.request;

import com.chikitsaspace.userservice.enums.UserType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record UserProfileRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotBlank @Email 
        String email,
        String phone,
        @NotNull UserType userType,
        String keycloakUserId,
        UUID departmentId,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String postalCode,
        String country) {
}
