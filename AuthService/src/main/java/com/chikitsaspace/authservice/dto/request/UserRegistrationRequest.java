package com.chikitsaspace.authservice.dto.request;

public record UserRegistrationRequest(String phone, String addressLine1, String addressLine2,
        String city, String state, String postalCode, String country) {
}
