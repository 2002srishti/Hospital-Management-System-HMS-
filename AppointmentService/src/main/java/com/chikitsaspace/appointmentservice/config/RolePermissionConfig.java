package com.chikitsaspace.appointmentservice.config;

import jakarta.annotation.PostConstruct;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configurable mapping of Keycloak realm roles to appointment permissions and scopes. */
@Component
@ConfigurationProperties(prefix = "app.authorization")
public class RolePermissionConfig {
    private static final Logger log = LoggerFactory.getLogger(RolePermissionConfig.class);
    private Map<String, Map<String, AuthorizationScope>> roles = new LinkedHashMap<>();
    public Map<String, Map<String, AuthorizationScope>> getRoles() { return roles; }
    public void setRoles(Map<String, Map<String, AuthorizationScope>> roles) { this.roles = roles == null ? new LinkedHashMap<>() : roles; }
    @PostConstruct public void logAuthorizationMappings() { log.info("AppointmentService authorization roles loaded: {}", roles.keySet()); }
    public Set<String> getPermissionsForRole(String role) {
        Map<String, AuthorizationScope> p = findRole(role);
        if (p == null) return Collections.emptySet();
        Set<String> result = new TreeSet<>(); p.keySet().stream().filter(k -> k != null && !k.isBlank()).map(k -> k.trim().toUpperCase(Locale.ROOT)).forEach(result::add);
        return Collections.unmodifiableSet(result);
    }
    public AuthorizationScope getScopeForPermission(String role, String permission) {
        if (permission == null) return null; Map<String, AuthorizationScope> p = findRole(role);
        return p == null ? null : p.entrySet().stream().filter(e -> e.getKey() != null && e.getKey().trim().equalsIgnoreCase(permission.trim())).map(Map.Entry::getValue).findFirst().orElse(null);
    }
    private Map<String, AuthorizationScope> findRole(String role) {
        return role == null ? null : roles.entrySet().stream().filter(e -> e.getKey() != null && e.getKey().trim().equalsIgnoreCase(role.trim())).map(Map.Entry::getValue).findFirst().orElse(null);
    }
}
