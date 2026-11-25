package com.citu.ojt.storage;

import com.citu.ojt.common.config.StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesReadsAndDeletesFile() throws Exception {
        LocalStorageService storage = new LocalStorageService(
                new StorageProperties("local", tempDir.toString(), null));

        byte[] content = "hello storage".getBytes(StandardCharsets.UTF_8);
        StorageService.StoredObject stored = storage.store(content, "Resume.PDF", "application/pdf");

        assertThat(stored.key()).endsWith(".pdf");
        assertThat(stored.checksum()).hasSize(64);
        assertThat(stored.size()).isEqualTo(content.length);

        try (InputStream stream = storage.open(stored.key())) {
            assertThat(stream.readAllBytes()).isEqualTo(content);
        }

        storage.delete(stored.key());
        assertThatThrownBy(() -> storage.open(stored.key())).isInstanceOf(RuntimeException.class);
    }

    @Test
    void rejectsPathTraversal() {
        LocalStorageService storage = new LocalStorageService(
                new StorageProperties("local", tempDir.toString(), null));

        assertThatThrownBy(() -> storage.open("../secret.txt"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
