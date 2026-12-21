package com.chikitsaspace.aiservice.dto;

import java.time.LocalDate;
import java.util.List;

public record AnalyticsOverview(
        LocalDate fromDate,
        LocalDate toDate,
        long reportsPendingReview,
        long reportsApproved,
        long reportsRejected,
        long activeKnowledgeDocuments,
        List<DepartmentInsight> departmentAppointments) {
}
