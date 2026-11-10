package com.stockdragon.libraries.seaweed.client;

import com.stockdragon.libraries.seaweed.config.SeaweedProperties;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class SeaweedS3ClientTest {

    private static final String BUCKET = "images";
    private static final byte[] CONTENT = {1, 2, 3};

    private final S3Client s3Client = mock(S3Client.class);
    private final SeaweedS3Client client = new SeaweedS3Client(
            s3Client, new SeaweedProperties("http://seaweed.test", "us-east-1", "key", "secret", BUCKET));

    @Test
    void returnsFileWithContentType() {
        GetObjectResponse response = GetObjectResponse.builder().contentType("image/png").build();
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(response, CONTENT));

        var result = client.get("a.png");

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo("a.png");
        assertThat(result.get().content()).isEqualTo(CONTENT);
        assertThat(result.get().contentType()).isEqualTo("image/png");
    }

    @Test
    void returnsEmptyWhenKeyIsMissing() {
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class))).thenThrow(NoSuchKeyException.builder().build());

        assertThat(client.get("missing.png")).isEmpty();
    }

    @Test
    void putsFileToConfiguredBucket() {
        client.put(StoredFile.png("a.png", CONTENT));

        verify(s3Client).putObject(
                org.mockito.ArgumentMatchers.<PutObjectRequest>argThat(r ->
                        BUCKET.equals(r.bucket()) && "a.png".equals(r.key()) && "image/png".equals(r.contentType())),
                any(RequestBody.class));
    }

    @Test
    void createsBucketAndRetriesWhenBucketIsMissing() {
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(NoSuchBucketException.builder().build())
                .thenReturn(null);

        client.put(StoredFile.png("a.png", CONTENT));

        verify(s3Client).createBucket(any(CreateBucketRequest.class));
        verify(s3Client, times(2)).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }
}
