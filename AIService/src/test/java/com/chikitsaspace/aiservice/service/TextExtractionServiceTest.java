package com.chikitsaspace.aiservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class TextExtractionServiceTest {
    private final TextExtractionService extraction = new TextExtractionService(1024);

    @Test
    void extractsPlainTextAndNormalizesTheFileName() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "../clinic/report.txt", "text/plain", "Lab results are attached.".getBytes());

        TextExtractionService.ExtractedDocument result = extraction.extract(file);

        assertEquals("report.txt", result.fileName());
        assertEquals("text/plain", result.contentType());
        assertEquals("Lab results are attached.", result.text());
    }

    @Test
    void rejectsUnsupportedContentTypes() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "script.html", "text/html", "<script>alert(1)</script>".getBytes());

        assertThrows(ResponseStatusException.class, () -> extraction.extract(file));
    }

    @Test
    void rejectsOversizedDocumentsBeforeParsing() {
        TextExtractionService limited = new TextExtractionService(4);
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.txt", "text/plain", "12345".getBytes());

        assertThrows(ResponseStatusException.class, () -> limited.extract(file));
    }
}
