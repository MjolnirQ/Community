package ru.nsu.community.adapter.out.s3;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.nsu.community.application.port.out.store.S3StoragePort;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Error;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.InputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class S3ImageStorageAdapter implements S3StoragePort {
    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final String bucket;
    private final Duration downloadUrlTtl;

    public S3ImageStorageAdapter(
            S3Presigner presigner,
            S3Client client,
            @Value("${s3.bucket}") String bucket,
            @Value("${s3.download-url-ttl}") Duration downloadUrlTtl
    ) {
        this.s3Client = client;
        this.presigner = presigner;
        this.bucket = bucket;
        this.downloadUrlTtl = downloadUrlTtl;
    }

    @Override
    public String createDownloadUrl(String objectKey) {
        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();

        GetObjectPresignRequest presignRequest =
                GetObjectPresignRequest.builder()
                        .getObjectRequest(getRequest)
                        .signatureDuration(downloadUrlTtl)
                        .build();

        return presigner.presignGetObject(presignRequest)
                .url()
                .toExternalForm();
    }

    @Override
    public void upload(String objectKey, InputStream input, long sizeBytes, String contentType) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .contentType(contentType)
                .build();
        try {
            s3Client.putObject(
                    request,
                    RequestBody.fromBytes(input.readAllBytes())
            );
        } catch (SdkException | IOException e) {
            throw new ImageStorageException("Failed to upload post image", e);
        }

    }

    @Override
    public void delete(String objectKey) {
        try {
            s3Client.deleteObject(
                    DeleteObjectRequest.builder()
                            .bucket(bucket)
                            .key(objectKey)
                            .build()
            );
        } catch (SdkException exception) {
            throw new ImageStorageException(
                    "Failed to delete post image",
                    exception
            );
        }
    }

    @Override
    public Set<String> deleteAll(List<String> objectKeys) {
        List<ObjectIdentifier> objects = objectKeys.stream()
                .map(key -> ObjectIdentifier.builder().key(key).build())
                .toList();

        DeleteObjectsRequest request = DeleteObjectsRequest.builder()
                .bucket(bucket)
                .delete(Delete.builder()
                        .objects(objects)
                        .quiet(true)
                        .build())
                .build();

        try {
            DeleteObjectsResponse response = s3Client.deleteObjects(request);
            return response.errors().stream()
                    .map(S3Error::key)
                    .collect(Collectors.toSet());
        } catch (SdkException exception) {
            throw new ImageStorageException("Failed to delete post images", exception);
        }
    }
}
