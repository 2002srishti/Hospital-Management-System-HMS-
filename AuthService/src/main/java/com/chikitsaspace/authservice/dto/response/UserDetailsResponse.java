package com.chikitsaspace.authservice.dto.response;

import com.chikitsaspace.authservice.enums.AccountStatus;
import com.chikitsaspace.authservice.enums.UserRole;
import java.util.List;

public record UserDetailsResponse(String id, String username, String email, String firstName,
        String lastName, boolean enabled, AccountStatus accountStatus, List<UserRole> roles) {
}
