package com.chikitsaspace.authservice.security;

import com.chikitsaspace.authservice.config.AuthorizationScope;
import com.chikitsaspace.authservice.config.RolePermissionConfig;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Enforces ALL/SELF scopes for endpoints addressed by Keycloak user ID. */
@Component("authScopeAuthorization")
public class AuthScopeAuthorization {
    private final RolePermissionConfig permissions;

    public AuthScopeAuthorization(RolePermissionConfig permissions) {
        this.permissions = permissions;
    }

    public boolean canAccessUser(Authentication authentication, String permission, String userId) {
        if (authentication == null || !authentication.isAuthenticated() || userId == null) return false;
        AuthorizationScope best = null;
        for (var authority : authentication.getAuthorities()) {
            String role = authority.getAuthority();
            if (role == null || !role.startsWith("ROLE_")) continue;
            AuthorizationScope scope = permissions.getScopeForPermission(role.substring(5), permission);
            if (scope == AuthorizationScope.ALL) return true;
            if (scope == AuthorizationScope.SELF) best = scope;
        }
        return best == AuthorizationScope.SELF && authentication.getName().equals(userId);
    }
}
