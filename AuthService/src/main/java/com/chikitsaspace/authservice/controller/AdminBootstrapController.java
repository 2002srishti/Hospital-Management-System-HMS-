package com.chikitsaspace.authservice.controller;

import com.chikitsaspace.authservice.client.KeycloakClient;
import com.chikitsaspace.authservice.client.UserServiceClient;
import com.chikitsaspace.authservice.dto.request.AdminBootstrapRequest;
import com.chikitsaspace.authservice.dto.response.UserRegistrationResponse;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/bootstrap")
public class AdminBootstrapController {
    private static final Object BOOTSTRAP_LOCK = new Object();
    private final KeycloakClient keycloak;
    private final UserServiceClient users;
    private final boolean enabled;
    private final String configuredSecret;

    public AdminBootstrapController(KeycloakClient keycloak, UserServiceClient users,
            @Value("${app.bootstrap.enabled:false}") boolean enabled,
            @Value("${app.bootstrap.secret:}") String configuredSecret) {
        this.keycloak = keycloak;
        this.users = users;
        this.enabled = enabled;
        this.configuredSecret = configuredSecret;
    }

    @PostMapping("/admin")
    public ResponseEntity<?> bootstrap(@RequestHeader(value = "X-Admin-Bootstrap-Secret", required = false) String suppliedSecret,
            @Valid @RequestBody AdminBootstrapRequest request) {
        if (!enabled || !StringUtils.hasText(configuredSecret))
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Admin bootstrap is disabled.");
        if (!constantTimeEquals(configuredSecret, suppliedSecret))
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid bootstrap secret.");

        synchronized (BOOTSTRAP_LOCK) {
            String email = request.email().trim().toLowerCase(Locale.ROOT);
            String username = StringUtils.hasText(request.username()) ? request.username().trim() : email;
            String firstName = request.firstName().trim();
            String lastName = request.lastName().trim();
            String keycloakId = keycloak.createInitialAdmin(email, username, firstName, lastName);

            Map<String, Object> provision = new LinkedHashMap<>();
            provision.put("keycloakUserId", keycloakId);
            provision.put("email", email);
            provision.put("firstName", firstName);
            provision.put("lastName", lastName);
            provision.put("userType", "SUPER_ADMIN");
            Map<String, Object> profile = users.provisionInitialAdmin(provision);
            if (profile == null || profile.get("id") == null)
                throw new IllegalStateException("User Service returned an empty initial Admin profile response");

            boolean invitationSent;
            try {
                keycloak.sendInternalUserInvitation(keycloakId);
                invitationSent = true;
            } catch (RuntimeException e) {
                invitationSent = false;
            }
            if (invitationSent) keycloak.markBootstrapCompleted(keycloakId);

            return ResponseEntity.status(HttpStatus.CREATED).body(new UserRegistrationResponse(keycloakId,
                    java.util.UUID.fromString(profile.get("id").toString()), email, "ACTIVE",
                    invitationSent ? "Keycloak password setup and verification invitation sent."
                            : "Account created; invitation delivery failed and can be retried by an administrator."));
        }
    }

    private boolean constantTimeEquals(String expected, String supplied) {
        if (!StringUtils.hasText(supplied)) return false;
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
    }
}
