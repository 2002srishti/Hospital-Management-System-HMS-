package com.chikitsaspace.authservice.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AdminBootstrapRequest(@NotBlank @Email String email, String username,
        @NotBlank String firstName, @NotBlank String lastName) { }
