package com.chikitsaspace.billingservice.client;

import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Component
public class AppointmentServiceClient {
    private final RestClient client;
    public AppointmentServiceClient(RestClient.Builder builder,
            @Value("${services.appointment-url:http://localhost:8083}") String baseUrl) { client = builder.baseUrl(baseUrl).build(); }
    public Map<String, Object> get(UUID id) {
        try { return client.get().uri("/api/v1/appointments/" + id).headers(h -> auth(h))
                .retrieve().body(new org.springframework.core.ParameterizedTypeReference<>() { }); }
        catch (Exception e) { throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Appointment Service lookup failed", e); }
    }
    private void auth(org.springframework.http.HttpHeaders headers) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt) headers.setBearerAuth(jwt.getToken().getTokenValue());
    }
}
