package com.chikitsaspace.userservice.dto.request;

import java.util.UUID;

public record UserProfileUpdateRequest(
        String firstName, String lastName, String phone, UUID departmentId,
        String addressLine1, String addressLine2, String city, String state,
        String postalCode, String country) {
}
