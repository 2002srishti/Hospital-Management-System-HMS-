package com.chikitsaspace.aiservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnalyticsRequest(@NotBlank @Size(max = 500) String question) {
}
