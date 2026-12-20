package com.chikitsaspace.userservice.dto.response;

import java.time.Instant;
import java.util.UUID;

public record DepartmentResponse(UUID id, String name, String description,
        boolean active, Instant createdAt, Instant updatedAt) {
}
