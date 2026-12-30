package com.ecopizza.catalog.infrastructure.out.storage;

import com.ecopizza.catalog.application.port.out.FileStoragePort;
import com.ecopizza.shared.exception.FileUploadException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageAdapter implements FileStoragePort {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Value("${app.upload.max-width:800}")
    private int maxWidth;

    @Value("${app.upload.max-height:800}")
    private int maxHeight;

    @Value("${app.upload.thumbnail-width:200}")
    private int thumbnailWidth;

    @Value("${app.upload.thumbnail-height:200}")
    private int thumbnailHeight;

    /**
     * Resuelve el directorio raíz de uploads independientemente de si la aplicación
     * se inicia desde Backend/ecopizza (gradlew bootRun) o desde la raíz del monorepo (IDE Run).
     */
    public static Path resolveUploadRoot(String uploadDir) {
        String dir = (uploadDir == null || uploadDir.isBlank()) ? "uploads" : uploadDir.trim();
        Path configured = Paths.get(dir);
        if (configured.isAbsolute()) {
            return configured.normalize();
        }
        if ("uploads".equals(dir)) {
            if (Files.exists(Paths.get("Backend", "ecopizza", "build.gradle"))) {
                return Paths.get("Backend", "ecopizza", dir).toAbsolutePath().normalize();
            }
            if (Files.exists(Paths.get("ecopizza", "build.gradle"))) {
                return Paths.get("ecopizza", dir).toAbsolutePath().normalize();
            }
        }
        return configured.toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Path uploadPath = resolveUploadRoot(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            Files.createDirectories(uploadPath.resolve("pizzas"));
            Files.createDirectories(uploadPath.resolve("extras"));
            Files.createDirectories(uploadPath.resolve("pizzas").resolve("thumbs"));
            Files.createDirectories(uploadPath.resolve("extras").resolve("thumbs"));
        } catch (IOException e) {
            throw new FileUploadException("No se pudo crear el directorio de uploads: " + e.getMessage(), e);
        }
    }

    @Override
    public String storeImageWithThumbnail(byte[] content, String originalFilename, String contentType, String subdirectory) {
        try {
            String extension = ImageProcessingSupport.getExtension(originalFilename);
            String baseName = UUID.randomUUID().toString();

            Path targetDir = resolveUploadRoot(uploadDir).resolve(subdirectory);
            Path thumbDir = targetDir.resolve("thumbs");
            Files.createDirectories(thumbDir);

            BufferedImage originalImage = ImageIO.read(new ByteArrayInputStream(content));

            if (originalImage != null) {
                BufferedImage resized = ImageProcessingSupport.resizeImage(originalImage, maxWidth, maxHeight);
                ImageProcessingSupport.EncodedImage mainEncoded = ImageProcessingSupport.encodeImageBytes(resized, extension);
                String storedFilename = baseName + mainEncoded.extension();
                Files.write(targetDir.resolve(storedFilename), mainEncoded.bytes());

                BufferedImage thumbnail = ImageProcessingSupport.resizeImage(originalImage, thumbnailWidth, thumbnailHeight);
                ImageProcessingSupport.EncodedImage thumbEncoded = ImageProcessingSupport.encodeImageBytes(thumbnail, mainEncoded.extension());
                Files.write(thumbDir.resolve(storedFilename), thumbEncoded.bytes());

                return "/uploads/" + subdirectory + "/" + storedFilename;
            }

            String uniqueFilename = baseName + extension;
            Files.write(targetDir.resolve(uniqueFilename), content);
            Files.write(thumbDir.resolve(uniqueFilename), content);
            return "/uploads/" + subdirectory + "/" + uniqueFilename;
        } catch (IOException e) {
            throw new FileUploadException("Error al guardar la imagen: " + e.getMessage(), e);
        }
    }

    @Override
    public String resolveThumbnailUrl(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith("/uploads/")) {
            return imageUrl;
        }
        if (imageUrl.contains("/thumbs/")) {
            return imageUrl;
        }
        int lastSlash = imageUrl.lastIndexOf('/');
        return imageUrl.substring(0, lastSlash) + "/thumbs" + imageUrl.substring(lastSlash);
    }

    @Override
    public boolean deleteFileAndThumbnail(String fileUrl) {
        if (fileUrl == null || !fileUrl.startsWith("/uploads/")) {
            return false;
        }
        try {
            String relativePath = fileUrl.substring("/uploads/".length());
            Path rootPath = resolveUploadRoot(uploadDir);
            Path filePath = rootPath.resolve(relativePath).normalize();
            if (!filePath.startsWith(rootPath)) {
                return false;
            }
            boolean mainDeleted = Files.deleteIfExists(filePath);

            String filename = filePath.getFileName().toString();
            Path thumbPath = filePath.getParent().resolve("thumbs").resolve(filename);
            Files.deleteIfExists(thumbPath);

            return mainDeleted;
        } catch (IOException e) {
            return false;
        }
    }

    public BufferedImage resizeImage(BufferedImage original, int targetWidth, int targetHeight) {
        return ImageProcessingSupport.resizeImage(original, targetWidth, targetHeight);
    }

    public BufferedImage resizeImageExact(BufferedImage original, int width, int height) {
        return ImageProcessingSupport.resizeImageExact(original, width, height);
    }
}
