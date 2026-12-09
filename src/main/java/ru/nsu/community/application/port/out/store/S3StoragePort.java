package ru.nsu.community.application.port.out.store;

import java.io.InputStream;
import java.util.List;
import java.util.Set;

public interface S3StoragePort {
    String createDownloadUrl(String objectKey);
    void upload(String objectKey, InputStream input, long sizeBytes, String contentType);
    void delete(String objectKey);
    Set<String> deleteAll(List<String> objectKeys);
}
