package com.chikitsaspace.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.chikitsaspace.aiservice.client.AppointmentServiceClient;
import com.chikitsaspace.aiservice.client.UserServiceClient;
import com.chikitsaspace.aiservice.entity.KnowledgeDocumentStatus;
import com.chikitsaspace.aiservice.entity.ReportStatus;
import com.chikitsaspace.aiservice.repository.KnowledgeDocumentRepository;
import com.chikitsaspace.aiservice.repository.MedicalReportRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AnalyticsServiceTest {
    @Test
    void overviewAggregatesAppointmentsByDepartmentAndUsesConfiguredPeriod() {
        AppointmentServiceClient appointments = mock(AppointmentServiceClient.class);
        UserServiceClient users = mock(UserServiceClient.class);
        MedicalReportRepository reports = mock(MedicalReportRepository.class);
        KnowledgeDocumentRepository documents = mock(KnowledgeDocumentRepository.class);
        UUID cardiologyId = UUID.randomUUID();
        when(users.getDepartments()).thenReturn(List.of(
                Map.of("id", cardiologyId.toString(), "name", "Cardiology")));
        when(appointments.getAppointments(any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of(
                Map.of("departmentId", cardiologyId.toString()),
                Map.of("departmentId", cardiologyId.toString()),
                Map.of("departmentId", UUID.randomUUID().toString()),
                Map.of("appointmentId", UUID.randomUUID().toString())));
        when(reports.countByStatus(ReportStatus.PENDING_REVIEW)).thenReturn(3L);
        when(reports.countByStatus(ReportStatus.APPROVED)).thenReturn(4L);
        when(reports.countByStatus(ReportStatus.REJECTED)).thenReturn(1L);
        when(documents.countByStatus(KnowledgeDocumentStatus.ACTIVE)).thenReturn(5L);
        AnalyticsService service = new AnalyticsService(
                appointments, users, reports, documents, mock(AiModelService.class), new ObjectMapper(), 7);

        var overview = service.overview();

        assertEquals(LocalDate.now().minusDays(6), overview.fromDate());
        assertEquals(LocalDate.now(), overview.toDate());
        assertEquals(3L, overview.reportsPendingReview());
        assertEquals(4L, overview.reportsApproved());
        assertEquals(1L, overview.reportsRejected());
        assertEquals(5L, overview.activeKnowledgeDocuments());
        assertEquals(2, overview.departmentAppointments().size());
        assertEquals("Cardiology", overview.departmentAppointments().get(0).departmentName());
        assertEquals(2L, overview.departmentAppointments().get(0).appointments());
        assertEquals("Unlisted department", overview.departmentAppointments().get(1).departmentName());
        assertEquals(1L, overview.departmentAppointments().get(1).appointments());
    }
}
