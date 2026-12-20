package com.chikitsaspace.authservice.service;

import com.chikitsaspace.authservice.client.KeycloakClient;
import com.chikitsaspace.authservice.client.UserServiceClient;
import com.chikitsaspace.authservice.dto.request.UserRegistrationRequest;
import com.chikitsaspace.authservice.dto.request.InternalUserRegistrationRequest;
import com.chikitsaspace.authservice.dto.response.UserDetailsResponse;
import com.chikitsaspace.authservice.dto.response.UserRegistrationResponse;
import com.chikitsaspace.authservice.entity.UserRoleMapping;
import com.chikitsaspace.authservice.enums.AccountStatus;
import com.chikitsaspace.authservice.enums.UserRole;
import com.chikitsaspace.authservice.repository.UserRoleMappingRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {
    private final KeycloakClient keycloak;
    private final UserRoleMappingRepository mappings;
    private final UserServiceClient userService;

    public AuthServiceImpl(KeycloakClient keycloak, UserRoleMappingRepository mappings,
            UserServiceClient userService) {
        this.keycloak = keycloak;
        this.mappings = mappings;
        this.userService = userService;
    }

    @Override
    @Transactional
    public UserRegistrationResponse register(Jwt jwt, UserRegistrationRequest request) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank())
            throw new IllegalArgumentException("A valid Keycloak identity is required");
        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) throw new IllegalArgumentException("The identity must include an email address");
        if (!Boolean.TRUE.equals(jwt.getClaim("email_verified")))
            throw new IllegalArgumentException("Email address must be verified before registration");
        String firstName = jwt.getClaimAsString("given_name");
        String lastName = jwt.getClaimAsString("family_name");
        if (firstName == null || firstName.isBlank() || lastName == null || lastName.isBlank())
            throw new IllegalArgumentException("The identity must include a first and last name");
        String keycloakId = jwt.getSubject();
        List<UserRole> currentRoles = keycloak.getRoles(keycloakId);
        if (currentRoles.stream().anyMatch(role -> role != UserRole.PATIENT))
            throw new IllegalArgumentException("Only identities without an internal role can self-register as patients");
        if (currentRoles.isEmpty()) keycloak.assignRoles(keycloakId, Set.of(UserRole.PATIENT));
        if (mappings.findByKeycloakUserId(keycloakId).isEmpty())
            mappings.save(new UserRoleMapping(keycloakId, UserRole.PATIENT, AccountStatus.ACTIVE));
        Map<String, Object> profileBody = new HashMap<>();
        profileBody.put("firstName", firstName); profileBody.put("lastName", lastName);
        profileBody.put("email", email.trim().toLowerCase(java.util.Locale.ROOT));
        profileBody.put("phone", request == null ? null : request.phone());
        profileBody.put("userType", UserRole.PATIENT.name()); profileBody.put("keycloakUserId", keycloakId);
        if (request != null) {
            profileBody.put("addressLine1", request.addressLine1()); profileBody.put("addressLine2", request.addressLine2());
            profileBody.put("city", request.city()); profileBody.put("state", request.state());
            profileBody.put("postalCode", request.postalCode()); profileBody.put("country", request.country());
        }
        // Provisioning is idempotent by Keycloak subject in UserService. Use its
        // trusted service-token endpoint because the caller's current JWT may not
        // yet contain PATIENT (we just assigned that role above).
        Map<String, Object> profile = userService.provisionUser(profileBody);
        Object profileId = profile == null ? null : profile.get("id");
        return new UserRegistrationResponse(keycloakId,
                profileId == null ? null : java.util.UUID.fromString(profileId.toString()),
                email, "ACTIVE", "Identity and credentials are managed by Keycloak.");
    }

    @Override public Map<String, Object> getCurrentUser(String accessToken) {
        return userService.getCurrentUser(accessToken);
    }

    @Override
    @Transactional
    public UserRegistrationResponse createInternalUser(Jwt caller, InternalUserRegistrationRequest request) {
        if (caller == null || caller.getSubject() == null || caller.getSubject().isBlank())
            throw new org.springframework.security.access.AccessDeniedException("Authenticated administrator is required");
        Object realmAccess = caller.getClaim("realm_access");
        Object rawRoles = realmAccess instanceof Map<?, ?> access ? access.get("roles") : null;
        boolean superAdmin = rawRoles instanceof java.util.Collection<?> assigned && assigned.stream()
                .anyMatch(role -> "SUPER_ADMIN".equalsIgnoreCase(String.valueOf(role)));
        if (request.userType() == UserRole.SUPER_ADMIN || request.userType() == UserRole.PATIENT)
            throw new IllegalArgumentException("Use bootstrap for SUPER_ADMIN and self-registration for PATIENT accounts");
        if (!superAdmin && request.userType() == UserRole.ADMIN)
            throw new org.springframework.security.access.AccessDeniedException("Only SUPER_ADMIN can create ADMIN accounts");
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        String keycloakId = keycloak.createUser(request.firstName().trim(), request.lastName().trim(), email,
                request.phone(), request.userType());
        try {
            keycloak.assignRoles(keycloakId, Set.of(request.userType()));
            Map<String, Object> profileBody = new HashMap<>();
            profileBody.put("firstName", request.firstName().trim());
            profileBody.put("lastName", request.lastName().trim());
            profileBody.put("email", email);
            profileBody.put("phone", request.phone());
            profileBody.put("userType", request.userType().name());
            profileBody.put("keycloakUserId", keycloakId);
            Map<String, Object> profile = userService.provisionUser(profileBody);
            mappings.save(new UserRoleMapping(keycloakId, request.userType(), AccountStatus.ACTIVE));
            Object profileId = profile == null ? null : profile.get("id");
            String inviteMessage = "Account created; password setup is required in Keycloak.";
            try {
                keycloak.sendInternalUserInvitation(keycloakId);
                inviteMessage = "Account created; Keycloak password setup and email verification invitation sent.";
            } catch (RuntimeException invitationFailure) {
                inviteMessage = "Account created; invitation delivery failed and must be retried by an administrator.";
            }
            return new UserRegistrationResponse(keycloakId,
                    profileId == null ? null : java.util.UUID.fromString(profileId.toString()), email, "ACTIVE", inviteMessage);
        } catch (RuntimeException e) {
            keycloak.deleteUser(keycloakId);
            throw e;
        }
    }

    @Override
    public void resendInvitation(String userId) {
        keycloak.getUser(userId);
        keycloak.sendInternalUserInvitation(userId);
    }

    @Override
    public UserDetailsResponse getUser(String userId) {
        Map<String, Object> user = keycloak.getUser(userId);
        List<UserRoleMapping> stored = mappings.findByKeycloakUserId(userId);
        AccountStatus status = stored.stream().map(UserRoleMapping::getAccountStatus).findFirst()
                .orElse(Boolean.TRUE.equals(user.get("enabled")) ? AccountStatus.ACTIVE : AccountStatus.INACTIVE);
        return new UserDetailsResponse(userId, string(user.get("username")), string(user.get("email")),
                string(user.get("firstName")), string(user.get("lastName")), Boolean.TRUE.equals(user.get("enabled")),
                status, keycloak.getRoles(userId));
    }

    @Override public List<UserRole> getRoles(String userId) { return keycloak.getRoles(userId); }

    @Override
    @Transactional
    public List<UserRole> setRoles(String userId, Set<UserRole> roles) {
        keycloak.getUser(userId);
        keycloak.assignRoles(userId, roles);
        mappings.deleteByKeycloakUserId(userId);
        mappings.saveAll(roles.stream().map(role -> new UserRoleMapping(userId, role, AccountStatus.ACTIVE)).toList());
        return List.copyOf(roles);
    }

    @Override
    @Transactional
    public AccountStatus setEnabled(String userId, boolean enabled) {
        keycloak.setEnabled(userId, enabled);
        List<UserRoleMapping> userMappings = mappings.findByKeycloakUserId(userId);
        AccountStatus status = enabled ? AccountStatus.ACTIVE : AccountStatus.INACTIVE;
        userMappings.forEach(mapping -> mapping.setAccountStatus(status));
        mappings.saveAll(userMappings);
        return status;
    }

    @Override public Map<String, Object> refresh(String refreshToken) { return keycloak.refresh(refreshToken); }
    @Override public void revoke(String refreshToken) { keycloak.revoke(refreshToken); }

    private String string(Object value) { return value == null ? null : value.toString(); }
}
