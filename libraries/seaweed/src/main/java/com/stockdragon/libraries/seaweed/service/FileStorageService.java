package com.stockdragon.libraries.seaweed.service;

import com.stockdragon.libraries.seaweed.api.FileStorage;
import com.stockdragon.libraries.seaweed.client.SeaweedS3Client;
import com.stockdragon.libraries.seaweed.exception.FileStorageException;
import com.stockdragon.libraries.seaweed.model.dto.StoredFile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class FileStorageService implements FileStorage {

    private final SeaweedS3Client client;
    private final ExecutorService seaweedExecutor;

    @Override
    public Optional<StoredFile> getFile(String id) {
        try {
            return client.get(id);
        } catch (SdkException e) {
            throw new FileStorageException("Cannot get file %s".formatted(id), e);
        }
    }

    @Override
    public List<StoredFile> getFiles(List<String> ids) {
        return inParallel(ids, this::getFile).stream()
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public void uploadFile(StoredFile file) {
        try {
            client.put(file);
        } catch (SdkException e) {
            throw new FileStorageException("Cannot upload file %s".formatted(file.id()), e);
        }
    }

    @Override
    public void uploadFiles(List<StoredFile> files) {
        inParallel(files, file -> {
            uploadFile(file);
            return file;
        });
    }

    private <T, R> List<R> inParallel(List<T> items, Function<T, R> task) {
        List<CompletableFuture<R>> futures = items.stream()
                .map(item -> CompletableFuture.supplyAsync(() -> task.apply(item), seaweedExecutor))
                .toList();
        try {
            return futures.stream().map(CompletableFuture::join).toList();
        } catch (CompletionException e) {
            throw e.getCause() instanceof RuntimeException cause ? cause : e;
        }
    }
}
