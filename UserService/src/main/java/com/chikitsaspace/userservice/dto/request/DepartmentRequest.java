package com.chikitsaspace.userservice.dto.request;

import jakarta.validation.constraints.NotBlank;

public record DepartmentRequest(@NotBlank String name, String description) {
}
