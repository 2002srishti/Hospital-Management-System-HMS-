package com.chikitsaspace.aiservice.client;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PrescriptionServiceClient {
    private final RestClient client;

    public PrescriptionServiceClient(RestClient.Builder builder, @Value("${app.services.prescription-url}") String url) {
        this.client = builder.baseUrl(url).build();
    }

    public Map<String, Object> getPrescription(UUID id) {
        try {
            Map<String, Object> prescription = client.get()
                    .uri("/api/v1/prescriptions/{id}", id)
                    .headers(this::forwardToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            if (prescription == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Prescription Service returned an empty response");
            }
            return prescription;
        } catch (RestClientResponseException exception) {
            throw downstreamFailure(exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Prescription Service lookup failed", exception);
        }
    }

    public List<Map<String, Object>> getPatientPrescriptions(UUID patientId) {
        try {
            List<Map<String, Object>> prescriptions = client.get()
                    .uri("/api/v1/prescriptions/patient/{patientId}", patientId)
                    .headers(this::forwardToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            return prescriptions == null ? List.of() : prescriptions;
        } catch (RestClientResponseException exception) {
            throw downstreamFailure(exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Prescription Service lookup failed", exception);
        }
    }

    private void forwardToken(HttpHeaders headers) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt) {
            headers.setBearerAuth(jwt.getToken().getTokenValue());
        }
    }

    private ResponseStatusException downstreamFailure(RestClientResponseException exception) {
        HttpStatus status = exception.getStatusCode().value() == 401 || exception.getStatusCode().value() == 403
                ? HttpStatus.FORBIDDEN
                : HttpStatus.BAD_GATEWAY;
        return new ResponseStatusException(status, "Prescription Service lookup failed", exception);
    }
}
