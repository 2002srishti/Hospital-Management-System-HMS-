package com.chikitsaspace.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chikitsaspace.aiservice.entity.KnowledgeDocument;
import com.chikitsaspace.aiservice.entity.KnowledgeDocumentStatus;
import com.chikitsaspace.aiservice.repository.KnowledgeDocumentRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

class KnowledgeDocumentServiceTest {
    private final KnowledgeDocumentRepository documents = mock(KnowledgeDocumentRepository.class);
    private final TextExtractionService extraction = mock(TextExtractionService.class);
    private final KnowledgeVectorService vectors = mock(KnowledgeVectorService.class);
    private final KnowledgeDocumentService service =
            new KnowledgeDocumentService(documents, extraction, vectors);

    @Test
    void successfulIngestionActivatesAndReturnsTheIndexedDocument() {
        MultipartFile file = mock(MultipartFile.class);
        when(extraction.extract(file)).thenReturn(
                new TextExtractionService.ExtractedDocument("guide.txt", "text/plain", "Hospital guide text"));
        when(documents.save(any(KnowledgeDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.ingest(file, " Visiting ", " general ", "staff");

        assertEquals(KnowledgeDocumentStatus.ACTIVE, response.status());
        assertEquals("Visiting", response.title());
        assertEquals("general", response.category());
        ArgumentCaptor<KnowledgeDocument> saved = ArgumentCaptor.forClass(KnowledgeDocument.class);
        verify(documents, times(2)).save(saved.capture());
        assertEquals(KnowledgeDocumentStatus.ACTIVE, saved.getAllValues().get(1).getStatus());
        verify(vectors).index(any(UUID.class), eq("Visiting"), eq("general"), eq("Hospital guide text"));
    }

    @Test
    void indexingFailurePersistsFailedStatusAndPropagatesTheError() {
        MultipartFile file = mock(MultipartFile.class);
        when(extraction.extract(file)).thenReturn(
                new TextExtractionService.ExtractedDocument("guide.txt", "text/plain", "Hospital guide text"));
        when(documents.save(any(KnowledgeDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "embedding provider unavailable"))
                .when(vectors).index(any(UUID.class), eq("Visiting"), eq("general"), eq("Hospital guide text"));

        assertThrows(
                ResponseStatusException.class,
                () -> service.ingest(file, "Visiting", "general", "staff"));

        ArgumentCaptor<KnowledgeDocument> saved = ArgumentCaptor.forClass(KnowledgeDocument.class);
        verify(documents, times(2)).save(saved.capture());
        assertEquals(KnowledgeDocumentStatus.FAILED, saved.getAllValues().get(1).getStatus());
    }

    @Test
    void invalidTitleIsRejectedBeforeReadingOrSavingTheFile() {
        assertEquals(400, assertThrows(
                ResponseStatusException.class,
                () -> service.ingest(mock(MultipartFile.class), " ", "general", "staff"))
                .getStatusCode().value());

        verifyNoInteractions(extraction, vectors);
        verify(documents, never()).save(any(KnowledgeDocument.class));
    }
}
