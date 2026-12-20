package com.chikitsaspace.userservice.dto.request;

public record UpdateMyProfileRequest(String firstName, String lastName, String phone,
        String addressLine1, String addressLine2, String city, String state,
        String postalCode, String country) { }
