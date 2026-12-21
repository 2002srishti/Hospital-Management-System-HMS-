package com.chikitsaspace.aiservice.client;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class UserServiceClient {
    private final RestClient client;

    public UserServiceClient(RestClient.Builder builder, @Value("${app.services.user-url}") String url) {
        this.client = builder.baseUrl(url).build();
    }

    public Map<String, Object> getCurrentProfile() {
        try {
            Map<String, Object> profile = client.get()
                    .uri("/api/v1/users/me")
                    .headers(this::forwardToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            if (profile == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User Service returned an empty profile");
            }
            return profile;
        } catch (RestClientResponseException exception) {
            throw downstreamFailure("User Service profile lookup", exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User Service profile lookup failed", exception);
        }
    }

    public List<Map<String, Object>> getDepartments() {
        try {
            List<Map<String, Object>> departments = client.get()
                    .uri("/api/v1/departments")
                    .headers(this::forwardToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            return departments == null ? List.of() : departments;
        } catch (RestClientResponseException exception) {
            throw downstreamFailure("User Service department lookup", exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User Service department lookup failed", exception);
        }
    }

    private void forwardToken(org.springframework.http.HttpHeaders headers) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt) {
            headers.setBearerAuth(jwt.getToken().getTokenValue());
        }
    }

    private ResponseStatusException downstreamFailure(String operation, RestClientResponseException exception) {
        HttpStatus status = exception.getStatusCode().value() == 401 || exception.getStatusCode().value() == 403
                ? HttpStatus.FORBIDDEN
                : HttpStatus.BAD_GATEWAY;
        return new ResponseStatusException(status, operation + " failed", exception);
    }
}
