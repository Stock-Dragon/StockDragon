package com.stockdragon.libraries.seaweed.client;

import com.stockdragon.libraries.seaweed.config.SeaweedProperties;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class SeaweedS3Client {

    private final S3Client s3Client;
    private final SeaweedProperties properties;

    public Optional<StoredFile> get(String id) {
        GetObjectRequest request = GetObjectRequest.builder().bucket(properties.bucket()).key(id).build();
        try {
            ResponseBytes<GetObjectResponse> response = s3Client.getObjectAsBytes(request);
            return Optional.of(new StoredFile(id, response.asByteArray(), response.response().contentType()));
        } catch (NoSuchKeyException | NoSuchBucketException e) {
            return Optional.empty();
        }
    }

    public void put(StoredFile file) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(properties.bucket())
                .key(file.id())
                .contentType(file.contentType())
                .build();
        try {
            s3Client.putObject(request, RequestBody.fromBytes(file.content()));
        } catch (NoSuchBucketException e) {
            createBucket();
            s3Client.putObject(request, RequestBody.fromBytes(file.content()));
        }
    }

    private void createBucket() {
        s3Client.createBucket(CreateBucketRequest.builder().bucket(properties.bucket()).build());
    }
}
