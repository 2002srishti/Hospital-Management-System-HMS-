package com.chikitsaspace.authservice.dto.request;

import com.chikitsaspace.authservice.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InternalUserRegistrationRequest(@NotBlank String firstName, @NotBlank String lastName,
        @NotBlank @Email String email, String phone, @NotNull UserRole userType) { }
