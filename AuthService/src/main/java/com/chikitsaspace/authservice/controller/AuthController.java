package com.chikitsaspace.authservice.controller;

import com.chikitsaspace.authservice.dto.request.UserRegistrationRequest;
import com.chikitsaspace.authservice.dto.response.UserDetailsResponse;
import com.chikitsaspace.authservice.dto.response.UserRegistrationResponse;
import com.chikitsaspace.authservice.enums.AccountStatus;
import com.chikitsaspace.authservice.service.AuthService;
import com.chikitsaspace.authservice.service.RoleService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;
import com.chikitsaspace.authservice.dto.request.RoleAssignmentRequest;
import com.chikitsaspace.authservice.dto.request.InternalUserRegistrationRequest;

@RestController
@Validated
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    private final RoleService roles;
    public AuthController(AuthService auth, RoleService roles) { this.auth = auth; this.roles = roles; }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserRegistrationResponse register(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UserRegistrationRequest request) { return auth.register(jwt, request); }

    @GetMapping("/me")
    public Map<String, Object> currentUser(@AuthenticationPrincipal Jwt jwt) {
        return auth.getCurrentUser(jwt.getTokenValue());
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('USER_PROVISION')")
    public UserRegistrationResponse createInternalUser(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody InternalUserRegistrationRequest request) {
        return auth.createInternalUser(jwt, request);
    }

    @PostMapping("/users/{userId}/invitation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('USER_PROVISION')")
    public void resendInvitation(@PathVariable String userId) { auth.resendInvitation(userId); }

    @GetMapping("/users/{userId}")
    @org.springframework.security.access.prepost.PreAuthorize("@authScopeAuthorization.canAccessUser(authentication, 'USER_VIEW', #userId)")
    public UserDetailsResponse user(@PathVariable String userId) { return auth.getUser(userId); }

    @GetMapping("/users/{userId}/roles")
    @org.springframework.security.access.prepost.PreAuthorize("@authScopeAuthorization.canAccessUser(authentication, 'ROLE_VIEW', #userId)")
    public List<?> roles(@PathVariable String userId) { return roles.get(userId); }

    @PostMapping("/users/{userId}/roles")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('ROLE_ASSIGN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignRoles(@AuthenticationPrincipal Jwt jwt, @PathVariable String userId,
            @Valid @RequestBody RoleAssignmentRequest request) {
        restrictElevatedRoles(jwt, request.roles());
        roles.assign(userId, request.roles());
    }

    @PutMapping("/users/{userId}/roles")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('ROLE_ASSIGN')")
    public List<?> updateRoles(@AuthenticationPrincipal Jwt jwt, @PathVariable String userId,
            @Valid @RequestBody RoleAssignmentRequest request) {
        restrictElevatedRoles(jwt, request.roles());
        return roles.update(userId, request.roles());
    }

    @PatchMapping("/users/{userId}/status")
    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('ACCOUNT_STATUS_EDIT')")
    public Map<String, String> status(@PathVariable String userId, @RequestBody StatusRequest request) {
        AccountStatus status = auth.setEnabled(userId, request.enabled());
        return Map.of("status", status.name());
    }

    @PostMapping("/token/refresh")
    public Map<String, Object> refresh(@RequestBody TokenRequest request) { return auth.refresh(request.refreshToken()); }

    @PostMapping("/token/revoke")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@RequestBody TokenRequest request) { auth.revoke(request.refreshToken()); }

    @GetMapping("/permissions/me")
    public Map<String, Object> permissions(@AuthenticationPrincipal Jwt jwt) {
        Object access = jwt.getClaim("realm_access");
        Object roles = access instanceof Map<?, ?> map && map.containsKey("roles")
                ? map.get("roles")
                : List.of();
        return Map.of("subject", jwt.getSubject(), "roles", roles, "scope", jwt.getClaimAsString("scope") == null ? "" : jwt.getClaimAsString("scope"));
    }

    public record StatusRequest(boolean enabled) { }
    public record TokenRequest(String refreshToken) { }

    private void restrictElevatedRoles(Jwt jwt, java.util.Set<com.chikitsaspace.authservice.enums.UserRole> requested) {
        boolean elevated = requested.contains(com.chikitsaspace.authservice.enums.UserRole.ADMIN)
                || requested.contains(com.chikitsaspace.authservice.enums.UserRole.SUPER_ADMIN);
        if (!elevated) return;
        Object access = jwt == null ? null : jwt.getClaim("realm_access");
        Object currentRoles = access instanceof Map<?, ?> map ? map.get("roles") : null;
        boolean superAdmin = currentRoles instanceof java.util.Collection<?> roles && roles.stream()
                .anyMatch(role -> "SUPER_ADMIN".equalsIgnoreCase(String.valueOf(role)));
        if (!superAdmin) throw new org.springframework.security.access.AccessDeniedException(
                "Only SUPER_ADMIN can assign ADMIN or SUPER_ADMIN roles");
    }
}
