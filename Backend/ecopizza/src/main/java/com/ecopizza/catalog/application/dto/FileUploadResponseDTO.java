package com.ecopizza.catalog.application.dto;

public record FileUploadResponseDTO(
        String imageUrl,
        String thumbnailUrl
) {}
