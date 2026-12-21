package com.chikitsaspace.aiservice.service;

import com.chikitsaspace.aiservice.dto.KnowledgeDocumentResponse;
import com.chikitsaspace.aiservice.dto.SourceCitation;
import com.chikitsaspace.aiservice.entity.KnowledgeDocument;
import com.chikitsaspace.aiservice.entity.KnowledgeDocumentStatus;
import com.chikitsaspace.aiservice.repository.KnowledgeDocumentRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class KnowledgeDocumentService {
    private final KnowledgeDocumentRepository documents;
    private final TextExtractionService extraction;
    private final KnowledgeVectorService vectors;

    public KnowledgeDocumentService(
            KnowledgeDocumentRepository documents,
            TextExtractionService extraction,
            KnowledgeVectorService vectors) {
        this.documents = documents;
        this.extraction = extraction;
        this.vectors = vectors;
    }

    public KnowledgeDocumentResponse ingest(
            MultipartFile file, String title, String category, String uploadedBy) {
        if (title == null || title.isBlank() || title.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must be between 1 and 255 characters");
        }
        if (category == null || category.isBlank() || category.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category must be between 1 and 100 characters");
        }

        TextExtractionService.ExtractedDocument extracted = extraction.extract(file);
        KnowledgeDocument document = documents.save(new KnowledgeDocument(
                title.strip(), category.strip(), extracted.fileName(), uploadedBy));
        try {
            vectors.index(document.getId(), document.getTitle(), document.getCategory(), extracted.text());
        } catch (ResponseStatusException exception) {
            document.markFailed();
            documents.save(document);
            throw exception;
        }
        document.markActive();
        return toResponse(documents.save(document));
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocumentResponse> activeDocuments() {
        return documents.findByStatusOrderByCreatedAtDesc(KnowledgeDocumentStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SourceCitation> search(String query, boolean externalProcessingConsent) {
        if (!externalProcessingConsent) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Consent to external embedding processing is required");
        }
        return vectors.search(query).stream()
                .map(KnowledgeVectorService.RetrievedChunk::citation)
                .distinct()
                .toList();
    }

    private KnowledgeDocumentResponse toResponse(KnowledgeDocument document) {
        return new KnowledgeDocumentResponse(
                document.getId(),
                document.getTitle(),
                document.getCategory(),
                document.getSourceName(),
                document.getStatus(),
                document.getCreatedAt());
    }
}
