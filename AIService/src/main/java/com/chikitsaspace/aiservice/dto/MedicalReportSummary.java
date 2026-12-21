package com.chikitsaspace.aiservice.dto;

import java.util.List;

public record MedicalReportSummary(
        String overview,
        List<String> keyFindings,
        List<String> abnormalFindings,
        List<String> followUpItems,
        String limitations) {
}
