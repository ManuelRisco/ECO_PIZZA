package com.ecopizza.catalog.application.port.out;

public interface FileStoragePort {

    String storeImageWithThumbnail(byte[] content, String originalFilename, String contentType, String subdirectory);

    String resolveThumbnailUrl(String imageUrl);

    boolean deleteFileAndThumbnail(String fileUrl);
}
