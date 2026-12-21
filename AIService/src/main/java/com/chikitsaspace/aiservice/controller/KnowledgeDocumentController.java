package com.chikitsaspace.aiservice.controller;

import com.chikitsaspace.aiservice.dto.KnowledgeDocumentResponse;
import com.chikitsaspace.aiservice.dto.KnowledgeSearchResponse;
import com.chikitsaspace.aiservice.service.KnowledgeDocumentService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/knowledge")
public class KnowledgeDocumentController {
    private final KnowledgeDocumentService service;

    public KnowledgeDocumentController(KnowledgeDocumentService service) {
        this.service = service;
    }

    @PostMapping(value = "/documents", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'SUPER_ADMIN')")
    public KnowledgeDocumentResponse ingest(
            @RequestParam("file") MultipartFile file,
            @RequestParam String title,
            @RequestParam String category,
            Authentication authentication) {
        return service.ingest(file, title, category, authentication.getName());
    }

    @GetMapping("/documents")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'SUPER_ADMIN')")
    public List<KnowledgeDocumentResponse> documents() {
        return service.activeDocuments();
    }

    @GetMapping("/search")
    public KnowledgeSearchResponse search(
            @RequestParam String query,
            @RequestParam(defaultValue = "false") boolean externalProcessingConsent) {
        return new KnowledgeSearchResponse(service.search(query, externalProcessingConsent));
    }
}
