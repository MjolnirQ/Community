package ru.nsu.community.application.port.out.store;

import java.io.InputStream;

public interface S3StoragePort {
    String createDownloadUrl(String objectKey);
    void upload(String objectKey, InputStream input, long sizeBytes, String contentType);
    void delete(String objectKey);
}
