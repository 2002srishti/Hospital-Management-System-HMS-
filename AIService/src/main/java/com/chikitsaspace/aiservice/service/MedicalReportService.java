package com.chikitsaspace.aiservice.service;

import com.chikitsaspace.aiservice.client.UserServiceClient;
import com.chikitsaspace.aiservice.client.AppointmentServiceClient;
import com.chikitsaspace.aiservice.dto.MedicalReportResponse;
import com.chikitsaspace.aiservice.dto.MedicalReportSummary;
import com.chikitsaspace.aiservice.entity.MedicalReport;
import com.chikitsaspace.aiservice.entity.ReportStatus;
import com.chikitsaspace.aiservice.repository.MedicalReportRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MedicalReportService {
    private final MedicalReportRepository reports;
    private final AppointmentServiceClient appointments;
    private final TextExtractionService extraction;
    private final UserServiceClient users;
    private final AiModelService ai;
    private final ObjectMapper objectMapper;

    public MedicalReportService(
            MedicalReportRepository reports,
            AppointmentServiceClient appointments,
            TextExtractionService extraction,
            UserServiceClient users,
            AiModelService ai,
            ObjectMapper objectMapper) {
        this.reports = reports;
        this.appointments = appointments;
        this.extraction = extraction;
        this.users = users;
        this.ai = ai;
        this.objectMapper = objectMapper;
    }

    public MedicalReportResponse upload(
            MultipartFile file, boolean externalProcessingConsent, Authentication authentication) {
        TextExtractionService.ExtractedDocument document = extraction.extract(file);
        Map<String, Object> profile = users.getCurrentProfile();
        Object patientId = profile.get("id");
        if (patientId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User Service profile has no patient identifier");
        }
        MedicalReport report = reports.save(new MedicalReport(
                UUID.fromString(patientId.toString()),
                authentication.getName(),
                document.fileName(),
                document.contentType(),
                document.text(),
                externalProcessingConsent));
        return toResponse(report, false);
    }

    public MedicalReportResponse summarize(UUID id, Authentication authentication) {
        MedicalReport report = reports.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medical report not found"));
        requireClinicianAccess(report, authentication);
        if (!report.isExternalProcessingConsent()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Patient consent is required before summarizing this report");
        }
        if (report.getStatus() != ReportStatus.PENDING_SUMMARY && report.getStatus() != ReportStatus.FAILED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Report is not awaiting a summary");
        }
        MedicalReportSummary summary = ai.summarizeMedicalReport(report.getExtractedText());
        try {
            report.setSummary(objectMapper.writeValueAsString(summary));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize the medical report summary", exception);
        }
        return toResponse(reports.save(report), true);
    }

    public MedicalReportResponse review(
            UUID id, boolean approved, String note, Authentication authentication) {
        MedicalReport report = reports.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medical report not found"));
        requireClinicianAccess(report, authentication);
        try {
            report.review(approved, authentication.getName(), note);
        } catch (IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
        }
        return toResponse(reports.save(report), true);
    }

    public List<MedicalReportResponse> mine(String ownerSubject) {
        return reports.findByOwnerSubjectOrderByCreatedAtDesc(ownerSubject).stream()
                .map(report -> toResponse(report, report.getStatus() == ReportStatus.APPROVED))
                .toList();
    }

    public List<MedicalReportResponse> reviewQueue(Authentication authentication) {
        List<MedicalReport> queue = reports.findByStatusInOrderByCreatedAtAsc(
                List.of(ReportStatus.PENDING_SUMMARY, ReportStatus.PENDING_REVIEW, ReportStatus.FAILED));
        if (hasRole(authentication, "ADMIN") || hasRole(authentication, "SUPER_ADMIN")) {
            return queue.stream().map(report -> toResponse(report, true)).toList();
        }

        UUID doctorId = profileId();
        Set<UUID> patientIds = appointments.getDoctorAppointments(doctorId).stream()
                .map(appointment -> appointment.get("patientId"))
                .filter(java.util.Objects::nonNull)
                .map(value -> UUID.fromString(value.toString()))
                .collect(Collectors.toSet());
        return queue.stream()
                .filter(report -> patientIds.contains(report.getPatientId()))
                .map(report -> toResponse(report, true))
                .toList();
    }

    public MedicalReportResponse get(UUID id, Authentication authentication) {
        MedicalReport report = reports.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Medical report not found"));
        boolean owner = report.getOwnerSubject().equals(authentication.getName());
        boolean clinician = hasRole(authentication, "ADMIN") || hasRole(authentication, "SUPER_ADMIN");
        if (!owner && !clinician) {
            requireClinicianAccess(report, authentication);
        }
        return toResponse(report, !owner || report.getStatus() == ReportStatus.APPROVED);
    }

    private void requireClinicianAccess(MedicalReport report, Authentication authentication) {
        if (hasRole(authentication, "ADMIN") || hasRole(authentication, "SUPER_ADMIN")) {
            return;
        }
        if (!hasRole(authentication, "DOCTOR") || !hasAppointmentWithPatient(report.getPatientId())) {
            throw new AccessDeniedException("You cannot access this report");
        }
    }

    private boolean hasAppointmentWithPatient(UUID patientId) {
        UUID doctorId = profileId();
        return appointments.getDoctorAppointments(doctorId).stream()
                .map(appointment -> appointment.get("patientId"))
                .filter(java.util.Objects::nonNull)
                .map(value -> UUID.fromString(value.toString()))
                .anyMatch(patientId::equals);
    }

    private UUID profileId() {
        Map<String, Object> profile = users.getCurrentProfile();
        Object id = profile.get("id");
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "User Service profile has no identifier");
        }
        return UUID.fromString(id.toString());
    }

    private MedicalReportResponse toResponse(MedicalReport report, boolean includeSummary) {
        MedicalReportSummary summary = includeSummary ? readSummary(report.getSummaryJson()) : null;
        return new MedicalReportResponse(
                report.getId(),
                report.getPatientId(),
                report.getFileName(),
                report.getStatus(),
                summary,
                report.getCreatedAt(),
                report.getReviewedBy(),
                report.getReviewedAt(),
                report.getReviewNote(),
                report.isExternalProcessingConsent());
    }

    private MedicalReportSummary readSummary(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, MedicalReportSummary.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Stored medical report summary is invalid", exception);
        }
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> ("ROLE_" + role).equals(authority.getAuthority()));
    }
}
