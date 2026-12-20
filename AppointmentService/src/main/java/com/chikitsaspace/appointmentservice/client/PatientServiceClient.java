package com.chikitsaspace.appointmentservice.client;

import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PatientServiceClient {
    private final RestClient client;
    public PatientServiceClient(RestClient.Builder builder,
            @Value("${services.user-url:http://localhost:8082}") String baseUrl) {
        client = builder.baseUrl(baseUrl).build();
    }
    public Map<String, Object> getPatient(UUID id) { return get("/api/v1/users/" + id); }
    public Map<String, Object> getDepartment(UUID id) { return get("/api/v1/departments/" + id); }
    public Map<String, Object> getCurrentUser() { return get("/api/v1/users/me"); }
    private Map<String, Object> get(String path) {
        try { return client.get().uri(path).headers(h -> {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication instanceof JwtAuthenticationToken jwt) h.setBearerAuth(jwt.getToken().getTokenValue());
        }).retrieve().body(new org.springframework.core.ParameterizedTypeReference<>() { }); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User Service lookup failed", e); }
    }
}
