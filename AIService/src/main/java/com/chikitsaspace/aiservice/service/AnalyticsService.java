package com.chikitsaspace.aiservice.service;

import com.chikitsaspace.aiservice.client.AppointmentServiceClient;
import com.chikitsaspace.aiservice.client.UserServiceClient;
import com.chikitsaspace.aiservice.dto.AnalyticsOverview;
import com.chikitsaspace.aiservice.dto.AnalyticsReport;
import com.chikitsaspace.aiservice.dto.DepartmentInsight;
import com.chikitsaspace.aiservice.entity.KnowledgeDocumentStatus;
import com.chikitsaspace.aiservice.entity.ReportStatus;
import com.chikitsaspace.aiservice.repository.KnowledgeDocumentRepository;
import com.chikitsaspace.aiservice.repository.MedicalReportRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

@Service
public class AnalyticsService {
    private static final String ANALYTICS_SYSTEM_PROMPT = """
            Create an operational summary using only the supplied aggregated metrics.
            Do not identify patients or infer causes, clinical outcomes, or trends not supported by the data.
            State the reporting period and explain when a metric is unavailable.
            """;

    private final AppointmentServiceClient appointments;
    private final UserServiceClient users;
    private final MedicalReportRepository reports;
    private final KnowledgeDocumentRepository documents;
    private final AiModelService model;
    private final ObjectMapper objectMapper;
    private final int appointmentLookbackDays;

    public AnalyticsService(
            AppointmentServiceClient appointments,
            UserServiceClient users,
            MedicalReportRepository reports,
            KnowledgeDocumentRepository documents,
            AiModelService model,
            ObjectMapper objectMapper,
            @Value("${app.analytics.appointment-lookback-days:90}") int appointmentLookbackDays) {
        this.appointments = appointments;
        this.users = users;
        this.reports = reports;
        this.documents = documents;
        this.model = model;
        this.objectMapper = objectMapper;
        if (appointmentLookbackDays < 1) {
            throw new IllegalArgumentException("Analytics lookback period must be at least one day");
        }
        this.appointmentLookbackDays = appointmentLookbackDays;
    }

    public AnalyticsOverview overview() {
        LocalDate toDate = LocalDate.now();
        LocalDate fromDate = toDate.minusDays(appointmentLookbackDays - 1L);
        Map<String, String> departmentNames = new HashMap<>();
        users.getDepartments().forEach(department ->
                departmentNames.put(String.valueOf(department.get("id")), String.valueOf(department.get("name"))));
        Map<String, Long> appointmentCounts = new HashMap<>();
        appointments.getAppointments(fromDate, toDate).forEach(appointment -> {
            Object departmentId = appointment.get("departmentId");
            if (departmentId != null) {
                appointmentCounts.merge(departmentId.toString(), 1L, Long::sum);
            }
        });
        List<DepartmentInsight> departmentInsights = appointmentCounts.entrySet().stream()
                .map(entry -> new DepartmentInsight(
                        entry.getKey(),
                        departmentNames.getOrDefault(entry.getKey(), "Unlisted department"),
                        entry.getValue()))
                .sorted(java.util.Comparator.comparing(DepartmentInsight::departmentName))
                .toList();

        return new AnalyticsOverview(
                fromDate,
                toDate,
                reports.countByStatus(ReportStatus.PENDING_REVIEW),
                reports.countByStatus(ReportStatus.APPROVED),
                reports.countByStatus(ReportStatus.REJECTED),
                documents.countByStatus(KnowledgeDocumentStatus.ACTIVE),
                departmentInsights);
    }

    public AnalyticsReport report(String question) {
        AnalyticsOverview data = overview();
        try {
            String metrics = objectMapper.writeValueAsString(data);
            String prompt = "Question: " + question + "\n\nAggregated metrics:\n" + metrics;
            return new AnalyticsReport(data, model.generateText(ANALYTICS_SYSTEM_PROMPT, prompt));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize aggregate metrics", exception);
        }
    }
}
