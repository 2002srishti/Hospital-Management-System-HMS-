package com.chikitsaspace.userservice.dto.response;

import com.chikitsaspace.userservice.enums.UserType;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.UUID;

public record UserProfileResponse(UUID id, String firstName, String lastName, String email,
        String phone, UserType userType, boolean active, UUID departmentId,
        String departmentName, String specialization, int experienceYears, BigDecimal consultationFee,
        Instant createdAt, Instant updatedAt) {
    public UserProfileResponse(UUID id, String firstName, String lastName, String email, String phone,
            UserType userType, boolean active, UUID departmentId, String departmentName,
            Instant createdAt, Instant updatedAt) {
        this(id, firstName, lastName, email, phone, userType, active, departmentId, departmentName,
                null, 0, BigDecimal.ZERO, createdAt, updatedAt);
    }
}
