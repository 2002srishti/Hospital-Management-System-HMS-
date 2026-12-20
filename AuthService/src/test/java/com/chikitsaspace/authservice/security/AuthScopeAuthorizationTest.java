package com.chikitsaspace.authservice.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.chikitsaspace.authservice.config.AuthorizationScope;
import com.chikitsaspace.authservice.config.RolePermissionConfig;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

class AuthScopeAuthorizationTest {
    @Test
    void selfScopeOnlyAllowsTheTokenSubject() {
        RolePermissionConfig config = new RolePermissionConfig();
        config.setRoles(Map.of("PATIENT", Map.of("USER_VIEW", AuthorizationScope.SELF)));
        AuthScopeAuthorization authorization = new AuthScopeAuthorization(config);
        var patient = new UsernamePasswordAuthenticationToken("patient-keycloak-id", "token",
                List.of(new SimpleGrantedAuthority("ROLE_PATIENT")));

        assertTrue(authorization.canAccessUser(patient, "USER_VIEW", "patient-keycloak-id"));
        assertFalse(authorization.canAccessUser(patient, "USER_VIEW", "another-user-id"));
    }

    @Test
    void allScopeAllowsOtherUsers() {
        RolePermissionConfig config = new RolePermissionConfig();
        config.setRoles(Map.of("ADMIN", Map.of("ROLE_VIEW", AuthorizationScope.ALL)));
        AuthScopeAuthorization authorization = new AuthScopeAuthorization(config);
        var admin = new UsernamePasswordAuthenticationToken("admin-id", "token",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        assertTrue(authorization.canAccessUser(admin, "ROLE_VIEW", "another-user-id"));
    }
}
