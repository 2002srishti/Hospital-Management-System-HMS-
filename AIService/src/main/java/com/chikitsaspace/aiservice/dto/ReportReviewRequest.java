package com.chikitsaspace.aiservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportReviewRequest(
        @NotNull Boolean approved,
        @Size(max = 2000) String note) {
}
