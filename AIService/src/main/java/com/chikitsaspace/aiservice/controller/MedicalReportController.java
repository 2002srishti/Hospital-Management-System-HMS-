package com.chikitsaspace.aiservice.controller;

import com.chikitsaspace.aiservice.dto.MedicalReportResponse;
import com.chikitsaspace.aiservice.dto.ReportReviewRequest;
import com.chikitsaspace.aiservice.service.MedicalReportService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/reports")
public class MedicalReportController {
    private final MedicalReportService service;

    public MedicalReportController(MedicalReportService service) {
        this.service = service;
    }

    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PATIENT')")
    public MedicalReportResponse upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "false") boolean externalProcessingConsent,
            Authentication authentication) {
        return service.upload(file, externalProcessingConsent, authentication);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('PATIENT')")
    public List<MedicalReportResponse> mine(Authentication authentication) {
        return service.mine(authentication.getName());
    }

    @GetMapping("/review-queue")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'SUPER_ADMIN')")
    public List<MedicalReportResponse> reviewQueue(Authentication authentication) {
        return service.reviewQueue(authentication);
    }

    @GetMapping("/{id}")
    public MedicalReportResponse get(@PathVariable UUID id, Authentication authentication) {
        return service.get(id, authentication);
    }

    @PostMapping("/{id}/summarize")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'SUPER_ADMIN')")
    public MedicalReportResponse summarize(@PathVariable UUID id, Authentication authentication) {
        return service.summarize(id, authentication);
    }

    @PatchMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'SUPER_ADMIN')")
    public MedicalReportResponse review(
            @PathVariable UUID id,
            @Valid @org.springframework.web.bind.annotation.RequestBody ReportReviewRequest request,
            Authentication authentication) {
        return service.review(id, request.approved(), request.note(), authentication);
    }
}
