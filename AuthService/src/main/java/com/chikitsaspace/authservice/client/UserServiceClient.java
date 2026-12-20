package com.chikitsaspace.authservice.client;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** User Service adapter: forwards user tokens for self-lookups and uses a service token for provisioning. */
@Component
public class UserServiceClient {
    private final RestClient restClient;
    private final KeycloakServiceTokenProvider tokenProvider;

    public UserServiceClient(RestClient.Builder builder, KeycloakServiceTokenProvider tokenProvider,
            @Value("${services.user-url:http://localhost:8082}") String baseUrl) {
        this.restClient = builder.clone().baseUrl(baseUrl).build();
        this.tokenProvider = tokenProvider;
    }

    public Map<String, Object> getCurrentUser(String userAccessToken) {
        return restClient.get().uri("/api/v1/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + userAccessToken)
                .accept(MediaType.APPLICATION_JSON).retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<>() { });
    }

    public Map<String, Object> provisionUser(Map<String, Object> request) {
        return provisionAt("/api/v1/internal/users/provision", request);
    }

    public Map<String, Object> provisionInitialAdmin(Map<String, Object> request) {
        return provisionAt("/api/v1/internal/users/provision/initial-admin", request);
    }

    private Map<String, Object> provisionAt(String path, Map<String, Object> request) {
        return restClient.post().uri(path)
                .headers(headers -> headers.setBearerAuth(tokenProvider.getAccessToken()))
                .contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
                .body(request).retrieve()
                .body(new org.springframework.core.ParameterizedTypeReference<>() { });
    }
}
