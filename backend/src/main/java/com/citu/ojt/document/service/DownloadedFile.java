package com.citu.ojt.document.service;

import java.io.InputStream;

public record DownloadedFile(
        InputStream stream,
        String filename,
        String contentType,
        long size
) {
}
