package com.chikitsaspace.userservice.dto.response;

import com.chikitsaspace.userservice.enums.UserType;
import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(UUID id, String firstName, String lastName, String email,
        String phone, UserType userType, boolean active, UUID departmentId,
        String departmentName, Instant createdAt, Instant updatedAt) {
}
