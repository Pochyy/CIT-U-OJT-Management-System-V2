package com.citu.ojt.storage;

import java.io.InputStream;

public interface StorageService {

    StoredObject store(byte[] content, String originalName, String contentType);

    InputStream open(String key);

    void delete(String key);

    record StoredObject(String key, String checksum, long size) {
    }
}
