package com.chikitsaspace.aiservice.service;

import com.chikitsaspace.aiservice.dto.SourceCitation;
import com.chikitsaspace.aiservice.config.ExternalAiProcessingPolicy;
import com.chikitsaspace.aiservice.entity.KnowledgeDocumentStatus;
import com.chikitsaspace.aiservice.repository.KnowledgeDocumentRepository;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class KnowledgeVectorService {
    private final ObjectProvider<VectorStore> vectorStores;
    private final TextChunker chunker;
    private final KnowledgeDocumentRepository documents;
    private final ExternalAiProcessingPolicy processingPolicy;
    private final int topK;

    public KnowledgeVectorService(
            ObjectProvider<VectorStore> vectorStores,
            TextChunker chunker,
            KnowledgeDocumentRepository documents,
            ExternalAiProcessingPolicy processingPolicy,
            @Value("${app.rag.top-k:5}") int topK) {
        this.vectorStores = vectorStores;
        this.chunker = chunker;
        this.documents = documents;
        this.processingPolicy = processingPolicy;
        this.topK = topK;
    }

    public void index(UUID documentId, String title, String category, String text) {
        processingPolicy.requireEnabled();
        VectorStore store = vectorStore();
        List<Document> chunks = chunker.split(text).stream()
                .map(content -> new Document(content, Map.of(
                        "documentId", documentId.toString(),
                        "title", title,
                        "category", category)))
                .toList();
        if (chunks.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "No indexable text was extracted");
        }
        store.add(chunks);
    }

    public List<RetrievedChunk> search(String query) {
        processingPolicy.requireEnabled();
        if (query == null || query.isBlank()) {
            return List.of();
        }
        List<Document> matches = vectorStore()
                .similaritySearch(SearchRequest.builder().query(query).topK(topK).build());
        List<UUID> documentIds = matches.stream()
                .map(document -> UUID.fromString(Objects.toString(document.getMetadata().get("documentId"))))
                .distinct()
                .toList();
        java.util.Set<UUID> activeDocuments = documents.findAllById(documentIds).stream()
                .filter(document -> document.getStatus() == KnowledgeDocumentStatus.ACTIVE)
                .map(com.chikitsaspace.aiservice.entity.KnowledgeDocument::getId)
                .collect(java.util.stream.Collectors.toSet());
        return matches.stream()
                .filter(document -> activeDocuments.contains(
                        UUID.fromString(Objects.toString(document.getMetadata().get("documentId")))))
                .map(document -> new RetrievedChunk(
                        document.getText(),
                        new SourceCitation(
                                UUID.fromString(Objects.toString(document.getMetadata().get("documentId"))),
                                Objects.toString(document.getMetadata().get("title"), "Hospital reference"),
                                Objects.toString(document.getMetadata().get("category"), "general"))))
                .toList();
    }

    private VectorStore vectorStore() {
        VectorStore store = vectorStores.getIfAvailable();
        if (store == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI embedding provider is disabled or not configured");
        }
        return store;
    }

    public record RetrievedChunk(String text, SourceCitation citation) {
    }
}
