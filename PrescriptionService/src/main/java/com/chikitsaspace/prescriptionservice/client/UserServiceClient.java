package com.chikitsaspace.prescriptionservice.client;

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
public class UserServiceClient {
    private final RestClient client;
    public UserServiceClient(RestClient.Builder builder, @Value("${services.user-url:http://localhost:8082}") String url) {
        client = builder.baseUrl(url).build();
    }
    public Map<String, Object> get(UUID id) {
        try { return client.get().uri("/api/v1/users/" + id).headers(this::forwardToken).retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<>() { }); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User Service lookup failed", e); }
    }
    public Map<String, Object> getEligibility(UUID id) {
        try { return client.get().uri("/api/v1/users/" + id + "/eligibility").headers(this::forwardToken).retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<>() { }); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User eligibility lookup failed", e); }
    }
    public Map<String, Object> getCurrentUser() {
        try { return client.get().uri("/api/v1/users/me").headers(this::forwardToken).retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<>() { }); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Current user lookup failed", e); }
    }
    private void forwardToken(org.springframework.http.HttpHeaders headers) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) headers.setBearerAuth(jwt.getToken().getTokenValue());
    }
}
