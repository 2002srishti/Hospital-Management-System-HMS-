package com.chikitsaspace.userservice.security;

import com.chikitsaspace.userservice.config.AuthorizationScope;
import com.chikitsaspace.userservice.config.RolePermissionConfig;
import com.chikitsaspace.userservice.repository.UserProfileRepository;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Applies ALL/SELF scopes to user-profile reads and updates. Unsupported or missing scopes deny access. */
@Component("userScopeAuthorization")
public class UserScopeAuthorization {
    private final RolePermissionConfig permissions;
    private final UserProfileRepository profiles;

    public UserScopeAuthorization(RolePermissionConfig permissions, UserProfileRepository profiles) {
        this.permissions = permissions;
        this.profiles = profiles;
    }

    public boolean canList(Authentication authentication, String permission) {
        return scope(authentication, permission) == AuthorizationScope.ALL;
    }

    public boolean canAccessSelf(Authentication authentication, String permission) {
        AuthorizationScope scope = scope(authentication, permission);
        return scope == AuthorizationScope.ALL || scope == AuthorizationScope.SELF;
    }

    public boolean canAccessProfile(Authentication authentication, String permission, UUID profileId) {
        AuthorizationScope scope = scope(authentication, permission);
        if (scope == AuthorizationScope.ALL) return true;
        if (scope != AuthorizationScope.SELF || authentication == null || profileId == null) return false;
        String subject = authentication.getName();
        return profiles.findById(profileId).map(profile -> subject.equals(profile.getKeycloakUserId())).orElse(false);
    }

    private AuthorizationScope scope(Authentication authentication, String permission) {
        if (authentication == null || !authentication.isAuthenticated()) return null;
        AuthorizationScope best = null;
        for (var authority : authentication.getAuthorities()) {
            String role = authority.getAuthority();
            if (role != null && role.startsWith("ROLE_")) {
                AuthorizationScope current = permissions.getScopeForPermission(role.substring(5), permission);
                if (current == AuthorizationScope.ALL) return current;
                if (current == AuthorizationScope.SELF) best = current;
            }
        }
        return best;
    }
}
