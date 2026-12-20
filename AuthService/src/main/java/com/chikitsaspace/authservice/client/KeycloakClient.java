package com.chikitsaspace.authservice.client;

import com.chikitsaspace.authservice.enums.UserRole;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import com.chikitsaspace.authservice.exception.KeycloakIntegrationException;

@Component
public class KeycloakClient {
    private final RestClient admin;
    private final String baseUrl;
    private final String realm;
    private final String clientId;
    private final String clientSecret;
    private final String userClientId;

    public KeycloakClient(RestClient keycloakAdminRestClient,
            @Value("${keycloak.base-url:http://localhost:8080}") String baseUrl,
            @Value("${keycloak.realm:chikitsaspace}") String realm,
            @Value("${keycloak.client-id:auth-service}") String clientId,
            @Value("${keycloak.client-secret:}") String clientSecret,
            @Value("${keycloak.user-client-id:${keycloak.client-id:auth-service}}") String userClientId) {
        this.admin = keycloakAdminRestClient;
        this.baseUrl = baseUrl;
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.userClientId = userClientId;
    }

    public String createUser(String firstName, String lastName, String email, String phone, UserRole userRole) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", email);
        body.put("email", email);
        body.put("firstName", firstName);
        body.put("lastName", lastName);
        body.put("enabled", true);
        body.put("emailVerified", false);
        body.put("requiredActions", List.of("UPDATE_PASSWORD"));
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("hmsAccountType", List.of("INTERNAL"));
        attributes.put("hmsUserType", List.of(userRole.name()));
        if (phone != null && !phone.isBlank()) attributes.put("phone", List.of(phone));
        body.put("attributes", attributes);
        try {
            URI location = admin.post().uri("/admin/realms/{realm}/users", realm)
                    .headers(h -> h.setBearerAuth(adminToken())).contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().toBodilessEntity().getHeaders().getLocation();
            if (location == null) throw new KeycloakIntegrationException("Keycloak did not return the new user location");
            return location.getPath().substring(location.getPath().lastIndexOf('/') + 1);
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) throw new IllegalArgumentException("An identity with this email already exists");
            throw integrationError("Could not create Keycloak user", e);
        }
    }

    /** Creates or resumes only the marked, incomplete one-time SUPER_ADMIN bootstrap identity. */
    public String createInitialAdmin(String email, String username, String firstName, String lastName) {
        String normalizedEmail = email.trim().toLowerCase(java.util.Locale.ROOT);
        ensureRealmRoleExists(UserRole.SUPER_ADMIN);
        List<Map<String, Object>> matches = admin.get()
                .uri("/admin/realms/{realm}/users?email={email}&exact=true", realm, normalizedEmail)
                .headers(h -> h.setBearerAuth(adminToken())).retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (matches != null && !matches.isEmpty()) {
            if (matches.size() != 1 || !isMarkedBootstrapAdmin(matches.get(0)))
                throw new IllegalStateException("A Keycloak identity already exists for this email and cannot be reused for bootstrap");
            Map<String, Object> user = matches.get(0);
            String id = String.valueOf(user.get("id"));
            Object attributesValue = user.get("attributes");
            if (attributesValue instanceof Map<?, ?> attributes
                    && attributes.get("hmsBootstrapCompleted") instanceof Collection<?> completed
                    && completed.stream().anyMatch(v -> "true".equalsIgnoreCase(String.valueOf(v))))
                throw new IllegalStateException("Initial SUPER_ADMIN bootstrap has already completed");
            assignRoles(id, List.of(UserRole.SUPER_ADMIN));
            return id;
        }
        if (hasSuperAdmin()) throw new IllegalStateException("A SUPER_ADMIN already exists; initial bootstrap is closed");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username == null || username.isBlank() ? normalizedEmail : username.trim());
        body.put("email", normalizedEmail);
        body.put("firstName", firstName.trim());
        body.put("lastName", lastName == null ? null : lastName.trim());
        body.put("enabled", true);
        body.put("emailVerified", false);
        body.put("requiredActions", List.of("UPDATE_PASSWORD", "VERIFY_EMAIL"));
        body.put("attributes", Map.of("hmsAccountType", List.of("INTERNAL"),
                "hmsUserType", List.of(UserRole.SUPER_ADMIN.name()), "hmsBootstrap", List.of("true")));
        try {
            URI location = admin.post().uri("/admin/realms/{realm}/users", realm)
                    .headers(h -> h.setBearerAuth(adminToken())).contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().toBodilessEntity().getHeaders().getLocation();
            if (location == null) throw new KeycloakIntegrationException("Keycloak did not return the bootstrap user's location");
            String id = location.getPath().substring(location.getPath().lastIndexOf('/') + 1);
            assignRoles(id, List.of(UserRole.SUPER_ADMIN));
            return id;
        } catch (RestClientResponseException e) {
            throw integrationError("Could not create initial SUPER_ADMIN", e);
        }
    }

    public void markBootstrapCompleted(String userId) {
        Map<String, Object> user = getUser(userId);
        if (!getRoles(userId).contains(UserRole.SUPER_ADMIN))
            throw new IllegalStateException("Cannot finish bootstrap: the identity has no SUPER_ADMIN role");
        Map<String, Object> attributes = new LinkedHashMap<>();
        if (user.get("attributes") instanceof Map<?, ?> existing)
            existing.forEach((key, value) -> attributes.put(String.valueOf(key), value));
        attributes.put("hmsAccountType", List.of("INTERNAL"));
        attributes.put("hmsUserType", List.of(UserRole.SUPER_ADMIN.name()));
        attributes.put("hmsBootstrap", List.of("true"));
        attributes.put("hmsBootstrapCompleted", List.of("true"));
        user.put("attributes", attributes);
        admin.put().uri("/admin/realms/{realm}/users/{id}", realm, userId)
                .headers(h -> h.setBearerAuth(adminToken())).contentType(MediaType.APPLICATION_JSON)
                .body(user).retrieve().toBodilessEntity();
    }

    public boolean hasSuperAdmin() {
        List<Map<String, Object>> users = admin.get()
                .uri("/admin/realms/{realm}/roles/{role}/users?first=0&max=1", realm, UserRole.SUPER_ADMIN.name())
                .headers(h -> h.setBearerAuth(adminToken())).retrieve()
                .body(new ParameterizedTypeReference<>() { });
        return users != null && !users.isEmpty();
    }

    private void ensureRealmRoleExists(UserRole role) {
        try {
            admin.get().uri("/admin/realms/{realm}/roles/{role}", realm, role.name())
                    .headers(h -> h.setBearerAuth(adminToken())).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND)
                throw new IllegalStateException("Required Keycloak realm role is missing: " + role.name(), e);
            throw integrationError("Could not inspect Keycloak realm role", e);
        }
    }

    private boolean isMarkedBootstrapAdmin(Map<String, Object> user) {
        if (user == null || !(user.get("attributes") instanceof Map<?, ?> attributes)) return false;
        return contains(attributes.get("hmsAccountType"), "INTERNAL")
                && contains(attributes.get("hmsUserType"), UserRole.SUPER_ADMIN.name())
                && contains(attributes.get("hmsBootstrap"), "true");
    }

    private boolean contains(Object values, String expected) {
        return values instanceof Collection<?> collection
                && collection.stream().anyMatch(value -> expected.equalsIgnoreCase(String.valueOf(value)));
    }

    public void deleteUser(String userId) {
        admin.delete().uri("/admin/realms/{realm}/users/{id}", realm, userId)
                .headers(h -> h.setBearerAuth(adminToken())).retrieve().toBodilessEntity();
    }

    public void sendInternalUserInvitation(String userId) {
        admin.post().uri("/admin/realms/{realm}/users/{id}/execute-actions-email", realm, userId)
                .headers(h -> h.setBearerAuth(adminToken())).contentType(MediaType.APPLICATION_JSON)
                .body(List.of("UPDATE_PASSWORD", "VERIFY_EMAIL")).retrieve().toBodilessEntity();
    }

    public Map<String, Object> getUser(String userId) {
        return admin.get().uri("/admin/realms/{realm}/users/{id}", realm, userId)
                .headers(h -> h.setBearerAuth(adminToken())).retrieve().body(new ParameterizedTypeReference<>() { });
    }

    public List<UserRole> getRoles(String userId) {
        List<Map<String, Object>> roles = admin.get()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, userId)
                .headers(h -> h.setBearerAuth(adminToken()))
                .retrieve().body(new ParameterizedTypeReference<>() { });
        if (roles == null) return List.of();
        return roles.stream().map(r -> String.valueOf(r.get("name")))
                .filter(n -> { try { UserRole.valueOf(n); return true; } catch (IllegalArgumentException e) { return false; } })
                .map(UserRole::valueOf).toList();
    }

    public void assignRoles(String userId, Collection<UserRole> desiredRoles) {
        List<Map<String, Object>> current = admin.get()
                .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, userId)
                .headers(h -> h.setBearerAuth(adminToken())).retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (current != null) {
            List<Map<String, Object>> managed = current.stream().filter(r -> isManagedRole(r.get("name"))).toList();
            if (!managed.isEmpty()) admin.method(org.springframework.http.HttpMethod.DELETE)
                    .uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, userId)
                    .headers(h -> h.setBearerAuth(adminToken())).contentType(MediaType.APPLICATION_JSON)
                    .body(managed).retrieve().toBodilessEntity();
        }
        if (desiredRoles == null || desiredRoles.isEmpty()) return;
        List<Map<String, Object>> mappings = new ArrayList<>();
        for (UserRole role : desiredRoles) {
            Map<String, Object> representation = admin.get()
                    .uri("/admin/realms/{realm}/roles/{role}", realm, role.name())
                    .headers(h -> h.setBearerAuth(adminToken())).retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() { });
            mappings.add(representation);
        }
        admin.post().uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, userId)
                .headers(h -> h.setBearerAuth(adminToken())).contentType(MediaType.APPLICATION_JSON)
                .body(mappings).retrieve().toBodilessEntity();
    }

    public void setEnabled(String userId, boolean enabled) {
        Map<String, Object> user = getUser(userId);
        user.put("enabled", enabled);
        admin.put().uri("/admin/realms/{realm}/users/{id}", realm, userId)
                .headers(h -> h.setBearerAuth(adminToken())).contentType(MediaType.APPLICATION_JSON)
                .body(user).retrieve().toBodilessEntity();
    }

    public Map<String, Object> refresh(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token"); form.add("client_id", userClientId);
        form.add("refresh_token", refreshToken);
        return RestClient.create().post().uri(baseUrl + "/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve()
                .body(new ParameterizedTypeReference<>() { });
    }

    public String serviceAccessToken() { return adminToken(); }

    public void revoke(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", userClientId);
        form.add("token", refreshToken); form.add("token_type_hint", "refresh_token");
        RestClient.create().post().uri(baseUrl + "/realms/{realm}/protocol/openid-connect/revoke", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().toBodilessEntity();
    }

    private String adminToken() {
        if (clientSecret.isBlank()) throw new KeycloakIntegrationException("KEYCLOAK_CLIENT_SECRET is not configured");
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials"); form.add("client_id", clientId); form.add("client_secret", clientSecret);
        Map<String, Object> token = RestClient.create().post()
                .uri(baseUrl + "/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve()
                .body(new ParameterizedTypeReference<>() { });
        Object accessToken = token == null ? null : token.get("access_token");
        if (accessToken == null) throw new KeycloakIntegrationException("Keycloak admin token response was empty");
        return accessToken.toString();
    }

    private boolean isManagedRole(Object name) {
        try { UserRole.valueOf(String.valueOf(name)); return true; } catch (IllegalArgumentException e) { return false; }
    }

    private KeycloakIntegrationException integrationError(String message, Exception cause) {
        return new KeycloakIntegrationException(message, cause);
    }
}
