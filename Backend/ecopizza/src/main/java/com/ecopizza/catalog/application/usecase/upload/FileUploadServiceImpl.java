package com.ecopizza.catalog.application.usecase.upload;

import com.ecopizza.catalog.application.port.in.FileUploadUseCase;
import com.ecopizza.catalog.application.port.out.FileStoragePort;
import com.ecopizza.shared.exception.FileUploadException;

import java.util.Set;

public class FileUploadServiceImpl implements FileUploadUseCase {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif"
    );

    private static final long MAX_FILE_SIZE = 5L * 1024L * 1024L;

    private final FileStoragePort fileStoragePort;

    public FileUploadServiceImpl(FileStoragePort fileStoragePort) {
        this.fileStoragePort = fileStoragePort;
    }

    @Override
    public String saveFile(byte[] content, String originalFilename, String contentType, long fileSize, String subdirectory) {
        if (content == null || content.length == 0 || fileSize <= 0) {
            throw new FileUploadException("El archivo est\u00e1 vac\u00edo o no fue proporcionado.");
        }

        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new FileUploadException(
                    "Tipo de archivo no permitido (" + contentType + "). Solo se aceptan: JPG, PNG, WEBP, GIF."
            );
        }

        if (fileSize > MAX_FILE_SIZE) {
            throw new FileUploadException(
                    "El archivo excede el tama\u00f1o m\u00e1ximo permitido (5MB). Tama\u00f1o actual: "
                            + String.format("%.2f MB", fileSize / (1024.0 * 1024.0))
            );
        }

        if (!"pizzas".equals(subdirectory) && !"extras".equals(subdirectory)) {
            throw new FileUploadException("Subdirectorio no v\u00e1lido: " + subdirectory);
        }

        return fileStoragePort.storeImageWithThumbnail(content, originalFilename, contentType, subdirectory);
    }

    @Override
    public boolean deleteFile(String fileUrl) {
        return fileStoragePort.deleteFileAndThumbnail(fileUrl);
    }

    @Override
    public String getThumbnailUrl(String imageUrl) {
        return fileStoragePort.resolveThumbnailUrl(imageUrl);
    }
}
