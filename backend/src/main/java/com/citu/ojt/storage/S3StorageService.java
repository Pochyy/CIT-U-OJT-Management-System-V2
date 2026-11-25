package com.citu.ojt.storage;

import com.citu.ojt.common.config.StorageProperties;
import com.citu.ojt.common.security.Tokens;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.InputStream;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3StorageService implements StorageService {

    private final S3Client s3Client;
    private final String bucket;
    private final String keyPrefix;

    public S3StorageService(S3Client s3Client, StorageProperties properties) {
        this.s3Client = s3Client;
        this.bucket = properties.s3().bucket();
        this.keyPrefix = properties.s3().keyPrefix() == null ? "" : properties.s3().keyPrefix();

        if (bucket == null || bucket.isBlank()) {
            throw new IllegalStateException("APP_S3_BUCKET is required when app.storage.provider=s3");
        }
    }

    @Override
    public StoredObject store(byte[] content, String originalName, String contentType) {
        String key = keyPrefix + UUID.randomUUID() + extension(originalName);

        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType(contentType)
                        .contentLength((long) content.length)
                        .build(),
                RequestBody.fromBytes(content)
        );

        return new StoredObject(key, Tokens.sha256(content), content.length);
    }

    @Override
    public InputStream open(String key) {
        return s3Client.getObject(GetObjectRequest.builder().bucket(bucket).key(key).build());
    }

    @Override
    public void delete(String key) {
        s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
    }

    private String extension(String originalName) {
        if (originalName == null) {
            return ".bin";
        }
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return ".bin";
        }
        String extension = originalName.substring(dot + 1)
                .replaceAll("[^A-Za-z0-9]", "")
                .toLowerCase();
        return extension.isBlank() || extension.length() > 10 ? ".bin" : "." + extension;
    }
}
