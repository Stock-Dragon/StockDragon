package com.stockdragon.libraries.seaweed.integration;

import com.stockdragon.libraries.seaweed.api.FileStorage;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(classes = SeaweedTestApplication.class)
public class FileStorageIntegrationTest {

    private static final int S3_PORT = 8333;
    private static final String S3_CONFIG_PATH = "/etc/seaweedfs/s3.json";
    private static final String S3_CONFIG = """
            {"identities":[{"name":"test","credentials":[{"accessKey":"test","secretKey":"test"}],
            "actions":["Admin","Read","Write","List","Tagging"]}]}
            """;

    @Container
    static GenericContainer<?> seaweed = new GenericContainer<>("chrislusf/seaweedfs:v3.33")
            .withCommand("server", "-dir=/data", "-s3", "-s3.config=" + S3_CONFIG_PATH, "-master.volumeSizeLimitMB=64")
            .withCopyToContainer(Transferable.of(S3_CONFIG), S3_CONFIG_PATH)
            .withExposedPorts(S3_PORT)
            .waitingFor(Wait.forListeningPort());

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("seaweed.endpoint", () -> "http://%s:%d".formatted(seaweed.getHost(), seaweed.getMappedPort(S3_PORT)));
        registry.add("seaweed.region", () -> "us-east-1");
        registry.add("seaweed.access-key", () -> "test");
        registry.add("seaweed.secret-key", () -> "test");
    }

    @Autowired
    private FileStorage fileStorage;

    @Autowired
    private S3Client s3Client;

    @Test
    void uploadsAndReadsBackSingleFile() {
        fileStorage.uploadFile(StoredFile.png("single.png", new byte[]{1, 2, 3}));

        var file = fileStorage.getFile("single.png");

        assertThat(file).isPresent();
        assertThat(file.get().content()).containsExactly(1, 2, 3);
        assertThat(file.get().contentType()).isEqualTo(StoredFile.PNG);
    }

    @Test
    void storesFilesInLogosBucket() {
        fileStorage.uploadFile(StoredFile.png("bucket-check.png", new byte[]{1}));

        assertThat(s3Client.listObjectsV2(r -> r.bucket("logos")).contents())
                .extracting(S3Object::key)
                .contains("bucket-check.png");
    }

    @Test
    void returnsEmptyForUnknownFile() {
        assertThat(fileStorage.getFile("unknown.png")).isEmpty();
    }

    @Test
    void uploadsAndReadsBackManyFiles() {
        var files = List.of(
                StoredFile.png("batch/1.png", new byte[]{1}),
                StoredFile.png("batch/2.png", new byte[]{2}),
                StoredFile.png("batch/3.png", new byte[]{3}));

        fileStorage.uploadFiles(files);
        var result = fileStorage.getFiles(List.of("batch/1.png", "batch/missing.png", "batch/3.png"));

        assertThat(result).extracting(StoredFile::id).containsExactly("batch/1.png", "batch/3.png");
        assertThat(result.get(1).content()).containsExactly(3);
    }
}
