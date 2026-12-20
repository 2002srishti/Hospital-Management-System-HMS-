package com.chikitsaspace.billingservice.client;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class UserServiceClient {
    private final RestClient client;
    public UserServiceClient(RestClient.Builder builder,
            @Value("${services.user-url:http://localhost:8082}") String baseUrl) {
        client = builder.baseUrl(baseUrl).build();
    }
    public Map<String, Object> getCurrentUser() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt))
            throw new org.springframework.security.access.AccessDeniedException("JWT caller is required for self-scoped billing access");
        return client.get().uri("/api/v1/users/me").headers(h -> h.setBearerAuth(jwt.getToken().getTokenValue()))
                .retrieve().body(new org.springframework.core.ParameterizedTypeReference<>() { });
    }
}
