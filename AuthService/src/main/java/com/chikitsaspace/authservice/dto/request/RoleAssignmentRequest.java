package com.chikitsaspace.authservice.dto.request;

import com.chikitsaspace.authservice.enums.UserRole;
import jakarta.validation.constraints.NotEmpty;
import java.util.Set;

public record RoleAssignmentRequest(@NotEmpty Set<UserRole> roles) {
}
