package com.stockdragon.libraries.seaweed.api;

import com.stockdragon.libraries.seaweed.model.dto.StoredFile;

import java.util.List;
import java.util.Optional;

public interface FileStorage {

    Optional<StoredFile> getFile(String id);

    List<StoredFile> getFiles(List<String> ids);

    void uploadFile(StoredFile file);

    void uploadFiles(List<StoredFile> files);
}
