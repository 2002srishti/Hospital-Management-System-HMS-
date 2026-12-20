package com.chikitsaspace.userservice.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Component
public class AppointmentServiceClient {
    private final RestClient client;

    public AppointmentServiceClient(RestClient.Builder builder,
            @Value("${services.appointment-url:http://localhost:8083}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    public Object doctorAvailability(UUID doctorId) { return get("/api/v1/availability/doctor/" + doctorId); }
    public Object patientAppointments(UUID patientId) { return get("/api/v1/appointments/patient/" + patientId); }

    private Object get(String path) {
        try {
            return client.get().uri(path).headers(headers -> {
                var authentication = SecurityContextHolder.getContext().getAuthentication();
                if (authentication instanceof JwtAuthenticationToken jwt) {
                    headers.setBearerAuth(jwt.getToken().getTokenValue());
                }
            }).retrieve().body(Object.class);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Appointment Service is unavailable", e);
        }
    }
}
