package com.citu.ojt.document.service;

import com.citu.ojt.common.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

final class DocumentFileValidator {

    private static final long MAX_BYTES = 10L * 1024 * 1024;

    private DocumentFileValidator() {
    }

    static ValidatedFile validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw invalid("FILE_REQUIRED", "Select a file to upload.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw invalid("FILE_TOO_LARGE", "Files must be 10 MB or smaller.");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw invalid("FILE_UNREADABLE", "Unable to read the uploaded file.");
        }

        if (content.length == 0) {
            throw invalid("FILE_REQUIRED", "Select a file to upload.");
        }

        String type = detectContentType(content);
        if (type == null) {
            throw invalid("UNSUPPORTED_FILE_TYPE", "Only PDF, PNG, and JPEG files are supported.");
        }

        return new ValidatedFile(content, sanitizeName(file.getOriginalFilename()), type);
    }

    private static String detectContentType(byte[] content) {
        if (content.length >= 5
                && content[0] == '%'
                && content[1] == 'P'
                && content[2] == 'D'
                && content[3] == 'F'
                && content[4] == '-') {
            return "application/pdf";
        }
        if (content.length >= 8
                && (content[0] & 0xFF) == 0x89
                && content[1] == 'P'
                && content[2] == 'N'
                && content[3] == 'G'
                && (content[4] & 0xFF) == 0x0D
                && (content[5] & 0xFF) == 0x0A
                && (content[6] & 0xFF) == 0x1A
                && (content[7] & 0xFF) == 0x0A) {
            return "image/png";
        }
        if (content.length >= 3
                && (content[0] & 0xFF) == 0xFF
                && (content[1] & 0xFF) == 0xD8
                && (content[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        return null;
    }

    private static String sanitizeName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "document";
        }
        String normalized = originalName.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        String name = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        name = name.replaceAll("[\\r\\n\\t]", "").trim();
        if (name.isBlank()) {
            return "document";
        }
        return name.length() <= 255 ? name : name.substring(0, 255);
    }

    private static ApiException invalid(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    record ValidatedFile(byte[] content, String originalName, String contentType) {
    }
}
