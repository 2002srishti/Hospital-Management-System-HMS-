package com.chikitsaspace.authservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class KeycloakConfig {
    @Bean
    RestClient keycloakAdminRestClient(RestClient.Builder builder,
            @Value("${keycloak.base-url:http://localhost:8080}") String baseUrl) {
        return builder.baseUrl(baseUrl).build();
    }
}
