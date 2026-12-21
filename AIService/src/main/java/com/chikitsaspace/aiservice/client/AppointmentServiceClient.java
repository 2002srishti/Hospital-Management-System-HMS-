package com.chikitsaspace.aiservice.client;

import java.time.LocalDate;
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
public class AppointmentServiceClient {
    private final RestClient client;

    public AppointmentServiceClient(RestClient.Builder builder, @Value("${app.services.appointment-url}") String url) {
        this.client = builder.baseUrl(url).build();
    }

    public Map<String, Object> getAppointment(UUID id) {
        try {
            Map<String, Object> appointment = client.get()
                    .uri("/api/v1/appointments/{id}", id)
                    .headers(this::forwardToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            if (appointment == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Appointment Service returned an empty response");
            }
            return appointment;
        } catch (RestClientResponseException exception) {
            throw downstreamFailure(exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Appointment Service lookup failed", exception);
        }
    }

    public List<Map<String, Object>> getPatientAppointments(UUID patientId) {
        try {
            List<Map<String, Object>> appointments = client.get()
                    .uri("/api/v1/appointments/patient/{patientId}", patientId)
                    .headers(this::forwardToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            return appointments == null ? List.of() : appointments;
        } catch (RestClientResponseException exception) {
            throw downstreamFailure(exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Appointment Service lookup failed", exception);
        }
    }

    public List<Map<String, Object>> getDoctorAppointments(UUID doctorId) {
        try {
            List<Map<String, Object>> appointments = client.get()
                    .uri("/api/v1/appointments/doctor/{doctorId}", doctorId)
                    .headers(this::forwardToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            return appointments == null ? List.of() : appointments;
        } catch (RestClientResponseException exception) {
            throw downstreamFailure(exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Appointment Service lookup failed", exception);
        }
    }

    public List<Map<String, Object>> getAppointments(LocalDate fromDate, LocalDate toDate) {
        try {
            List<Map<String, Object>> result = client.get()
                    .uri(uriBuilder -> uriBuilder.path("/api/v1/appointments")
                            .queryParam("fromDate", fromDate)
                            .queryParam("toDate", toDate)
                            .build())
                    .headers(this::forwardToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            return result == null ? List.of() : result;
        } catch (RestClientResponseException exception) {
            throw downstreamFailure(exception);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Appointment Service lookup failed", exception);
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
        return new ResponseStatusException(status, "Appointment Service lookup failed", exception);
    }
}
