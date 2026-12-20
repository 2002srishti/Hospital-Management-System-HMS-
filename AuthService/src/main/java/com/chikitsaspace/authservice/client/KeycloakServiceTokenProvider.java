package com.chikitsaspace.authservice.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** Obtains service-account tokens used only for trusted service-to-service calls. */
@Component
public class KeycloakServiceTokenProvider {
    private final RestClient restClient;
    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;

    public KeycloakServiceTokenProvider(RestClient.Builder builder,
            @Value("${keycloak.service-token-url:http://localhost:8080/realms/chikitsaspace/protocol/openid-connect/token}") String tokenUrl,
            @Value("${keycloak.service-client-id:${keycloak.client-id:auth-service}}") String clientId,
            @Value("${keycloak.service-client-secret:${keycloak.client-secret:}}") String clientSecret) {
        this.restClient = builder.clone().build();
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public String getAccessToken() {
        if (clientId.isBlank() || clientSecret.isBlank()) {
            throw new IllegalStateException("Keycloak service-account client credentials are not configured");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        TokenResponse response = restClient.post().uri(tokenUrl)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form).retrieve().body(TokenResponse.class);
        if (response == null || response.accessToken == null || response.accessToken.isBlank()) {
            throw new IllegalStateException("Keycloak did not return a service-account access token");
        }
        return response.accessToken;
    }

    private static class TokenResponse {
        @JsonProperty("access_token")
        private String accessToken;
    }
}
