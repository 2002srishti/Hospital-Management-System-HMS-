package com.chikitsaspace.aiservice.service;

import java.io.IOException;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TextExtractionService {
    private static final int MAX_EXTRACTED_CHARACTERS = 100_000;
    private static final Tika TIKA = new Tika();
    private static final java.util.Set<String> ALLOWED_TYPES = java.util.Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "text/plain");

    private final long maxFileSizeBytes;

    public TextExtractionService(@Value("${app.uploads.max-file-size-bytes:10485760}") long maxFileSizeBytes) {
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public ExtractedDocument extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Upload a non-empty document");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Document exceeds the upload size limit");
        }

        try {
            String detectedType = TIKA.detect(file.getInputStream(), file.getOriginalFilename());
            if (!ALLOWED_TYPES.contains(detectedType)) {
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only PDF, DOC, DOCX, and plain-text files are supported");
            }

            String text = TIKA.parseToString(file.getInputStream()).strip();
            if (text.isBlank()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "No readable text was found in the document");
            }
            if (text.length() > MAX_EXTRACTED_CHARACTERS) {
                text = text.substring(0, MAX_EXTRACTED_CHARACTERS);
            }

            String originalName = StringUtils.cleanPath(
                    file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename());
            String fileName = originalName.substring(originalName.lastIndexOf('/') + 1);
            if (fileName.isBlank() || fileName.length() > 255) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File name must be between 1 and 255 characters");
            }
            return new ExtractedDocument(fileName, detectedType, text);
        } catch (IOException | TikaException exception) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Document text extraction failed", exception);
        }
    }

    public record ExtractedDocument(String fileName, String contentType, String text) {
    }
}
