package com.ecopizza.catalog.application.port.in;

public interface FileUploadUseCase {

    String saveFile(byte[] content, String originalFilename, String contentType, long fileSize, String subdirectory);

    String getThumbnailUrl(String imageUrl);

    boolean deleteFile(String fileUrl);
}
