package com.stockdragon.libraries.seaweed.model.dto;

public record StoredFile(String id, byte[] content, String contentType) {

    public static final String PNG = "image/png";

    public static StoredFile png(String id, byte[] content) {
        return new StoredFile(id, content, PNG);
    }
}
