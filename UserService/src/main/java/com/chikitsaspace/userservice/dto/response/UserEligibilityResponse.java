package com.chikitsaspace.userservice.dto.response;

import com.chikitsaspace.userservice.enums.UserType;
import java.util.UUID;

/** Minimal profile facts used by prescription workflows; contains no patient contact details. */
public record UserEligibilityResponse(UUID id, UserType userType, boolean active) {
}
