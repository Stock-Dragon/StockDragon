package com.stockdragon.libraries.seaweed.service;

import com.stockdragon.libraries.seaweed.client.SeaweedS3Client;
import com.stockdragon.libraries.seaweed.exception.FileStorageException;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.exception.SdkClientException;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class FileStorageServiceTest {

    private static final StoredFile FIRST = StoredFile.png("a.png", new byte[]{1});
    private static final StoredFile SECOND = StoredFile.png("b.png", new byte[]{2});

    private final SeaweedS3Client client = mock(SeaweedS3Client.class);
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final FileStorageService service = new FileStorageService(client, executor);

    @AfterEach
    void tearDown() {
        executor.close();
    }

    @Test
    void returnsFileFromClient() {
        when(client.get("a.png")).thenReturn(Optional.of(FIRST));

        assertThat(service.getFile("a.png")).contains(FIRST);
    }

    @Test
    void getFilesKeepsOrderAndSkipsMissing() {
        when(client.get("a.png")).thenReturn(Optional.of(FIRST));
        when(client.get("missing.png")).thenReturn(Optional.empty());
        when(client.get("b.png")).thenReturn(Optional.of(SECOND));

        assertThat(service.getFiles(List.of("a.png", "missing.png", "b.png"))).containsExactly(FIRST, SECOND);
    }

    @Test
    void uploadFilesUploadsEveryFile() {
        service.uploadFiles(List.of(FIRST, SECOND));

        verify(client).put(FIRST);
        verify(client).put(SECOND);
    }

    @Test
    void wrapsSdkFailureOnUpload() {
        doThrow(SdkClientException.create("boom")).when(client).put(FIRST);

        assertThatThrownBy(() -> service.uploadFile(FIRST))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("a.png");
    }

    @Test
    void uploadFilesFailsWhenAnyUploadFails() {
        doThrow(SdkClientException.create("boom")).when(client).put(SECOND);

        assertThatThrownBy(() -> service.uploadFiles(List.of(FIRST, SECOND)))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("b.png");
    }
}
