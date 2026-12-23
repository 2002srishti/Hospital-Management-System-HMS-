package com.chikitsaspace.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chikitsaspace.aiservice.client.AppointmentServiceClient;
import com.chikitsaspace.aiservice.client.UserServiceClient;
import com.chikitsaspace.aiservice.dto.MedicalReportResponse;
import com.chikitsaspace.aiservice.entity.MedicalReport;
import com.chikitsaspace.aiservice.entity.ReportStatus;
import com.chikitsaspace.aiservice.repository.MedicalReportRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;

class MedicalReportServiceAuthorizationTest {
    private static final UUID REPORT_ID = UUID.randomUUID();
    private static final UUID PATIENT_ID = UUID.randomUUID();
    private static final UUID DOCTOR_ID = UUID.randomUUID();

    private final MedicalReportRepository reports = mock(MedicalReportRepository.class);
    private final AppointmentServiceClient appointments = mock(AppointmentServiceClient.class);
    private final UserServiceClient users = mock(UserServiceClient.class);
    private final MedicalReportService service = new MedicalReportService(
            reports,
            appointments,
            mock(TextExtractionService.class),
            users,
            mock(AiModelService.class),
            new ObjectMapper());

    @Test
    void hidesUnapprovedSummaryFromPatientOwner() {
        MedicalReport report = report();
        when(reports.findById(REPORT_ID)).thenReturn(Optional.of(report));

        MedicalReportResponse response = service.get(REPORT_ID, authentication("patient-sub", "PATIENT"));

        assertNull(response.summary());
    }

    @Test
    void revealsApprovedSummaryToPatientOwner() {
        MedicalReport report = report();
        report.review(true, "doctor-sub", null);
        when(reports.findById(REPORT_ID)).thenReturn(Optional.of(report));

        MedicalReportResponse response = service.get(REPORT_ID, authentication("patient-sub", "PATIENT"));

        assertNotNull(response.summary());
    }

    @Test
    void deniesDoctorsWithoutAnAppointmentRelationship() {
        when(reports.findById(REPORT_ID)).thenReturn(Optional.of(report()));
        when(users.getCurrentProfile()).thenReturn(Map.of("id", DOCTOR_ID.toString()));
        when(appointments.getDoctorAppointments(DOCTOR_ID)).thenReturn(List.of());

        assertThrows(
                AccessDeniedException.class,
                () -> service.get(REPORT_ID, authentication("doctor-sub", "DOCTOR")));
    }

    @Test
    void includesReportsAwaitingSummaryAndExposesConsentToAuthorizedClinicians() {
        MedicalReport awaitingConsent = new MedicalReport(
                PATIENT_ID, "patient-sub", "awaiting-consent.txt", "text/plain", "report text", false);
        MedicalReport awaitingReview = report();
        when(reports.findByStatusInOrderByCreatedAtAsc(anyCollection()))
                .thenReturn(List.of(awaitingConsent, awaitingReview));
        when(users.getCurrentProfile()).thenReturn(Map.of("id", DOCTOR_ID.toString()));
        when(appointments.getDoctorAppointments(DOCTOR_ID))
                .thenReturn(List.of(Map.of("patientId", PATIENT_ID.toString())));

        List<MedicalReportResponse> response = service.reviewQueue(authentication("doctor-sub", "DOCTOR"));

        assertEquals(2, response.size());
        assertFalse(response.get(0).externalProcessingConsent());
        assertEquals(ReportStatus.PENDING_SUMMARY, response.get(0).status());
    }

    private MedicalReport report() {
        MedicalReport report = new MedicalReport(
                PATIENT_ID, "patient-sub", "report.txt", "text/plain", "report text", true);
        report.setSummary("""
                {"overview":"Clinician-reviewed summary","keyFindings":[],"abnormalFindings":[],
                "followUpItems":[],"limitations":"Draft"}
                """);
        return report;
    }

    private TestingAuthenticationToken authentication(String subject, String role) {
        return new TestingAuthenticationToken(subject, "unused", "ROLE_" + role);
    }
}
