package com.chikitsaspace.aiservice.controller;

import com.chikitsaspace.aiservice.dto.AnalyticsOverview;
import com.chikitsaspace.aiservice.dto.AnalyticsReport;
import com.chikitsaspace.aiservice.dto.AnalyticsRequest;
import com.chikitsaspace.aiservice.service.AnalyticsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AnalyticsController {
    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public AnalyticsOverview overview() {
        return service.overview();
    }

    @PostMapping("/report")
    public AnalyticsReport report(@Valid @RequestBody AnalyticsRequest request) {
        return service.report(request.question());
    }
}
