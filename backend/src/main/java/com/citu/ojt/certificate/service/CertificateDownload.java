package com.citu.ojt.certificate.service;

import java.io.InputStream;

public record CertificateDownload(
        InputStream stream,
        String filename,
        String contentType,
        long size
) {
}
