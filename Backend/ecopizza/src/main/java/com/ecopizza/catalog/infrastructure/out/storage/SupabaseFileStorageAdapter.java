package com.ecopizza.catalog.infrastructure.out.storage;

import com.ecopizza.catalog.application.port.out.FileStoragePort;
import com.ecopizza.shared.exception.FileUploadException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

/**
 * Adaptador de almacenamiento en Supabase Storage para despliegues efímeros (Render).
 */
@Component
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "supabase")
public class SupabaseFileStorageAdapter implements FileStoragePort {

    private static final Logger log = LoggerFactory.getLogger(SupabaseFileStorageAdapter.class);
    private static final String PUBLIC_OBJECT_SEGMENT = "/storage/v1/object/public/";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Value("${app.storage.supabase.url:}")
    private String supabaseUrl;

    @Value("${app.storage.supabase.service-key:}")
    private String serviceKey;

    @Value("${app.storage.supabase.bucket:ecopizza-uploads}")
    private String bucket = "ecopizza-uploads";

    @Value("${app.upload.max-width:800}")
    private int maxWidth = 800;

    @Value("${app.upload.max-height:800}")
    private int maxHeight = 800;

    @Value("${app.upload.thumbnail-width:200}")
    private int thumbnailWidth = 200;

    @Value("${app.upload.thumbnail-height:200}")
    private int thumbnailHeight = 200;

    @PostConstruct
    public void validateOnStartup() {
        if (!isConfigured()) {
            log.warn("STORAGE_PROVIDER=supabase está activo, pero SUPABASE_URL o SUPABASE_SERVICE_ROLE_KEY no están configurados.");
        }
    }

    @Override
    public String storeImageWithThumbnail(byte[] content, String originalFilename, String contentType, String subdirectory) {
        ensureConfigured();
        try {
            String extension = ImageProcessingSupport.getExtension(originalFilename);
            String baseName = UUID.randomUUID().toString();
            String safeSubdir = subdirectory != null ? subdirectory.replaceAll("^/+|/+$", "") : "general";

            BufferedImage originalImage = ImageIO.read(new ByteArrayInputStream(content));
            byte[] mainBytes;
            byte[] thumbBytes;
            String storedExtension;
            String mimeType;

            if (originalImage != null) {
                BufferedImage resized = ImageProcessingSupport.resizeImage(originalImage, maxWidth, maxHeight);
                ImageProcessingSupport.EncodedImage mainEncoded = ImageProcessingSupport.encodeImageBytes(resized, extension);
                mainBytes = mainEncoded.bytes();
                storedExtension = mainEncoded.extension();
                mimeType = mainEncoded.mimeType();

                BufferedImage thumb = ImageProcessingSupport.resizeImage(originalImage, thumbnailWidth, thumbnailHeight);
                thumbBytes = ImageProcessingSupport.encodeImageBytes(thumb, storedExtension).bytes();
            } else {
                mainBytes = content;
                thumbBytes = content;
                storedExtension = extension;
                mimeType = (contentType != null && !contentType.isBlank())
                        ? contentType
                        : ImageProcessingSupport.getMimeType(extension);
            }

            String filename = baseName + storedExtension;
            String mainObjectPath = safeSubdir + "/" + filename;
            String thumbObjectPath = safeSubdir + "/thumbs/" + filename;

            uploadObject(mainObjectPath, mainBytes, mimeType);
            uploadObject(thumbObjectPath, thumbBytes, mimeType);

            return normalizedBaseUrl() + PUBLIC_OBJECT_SEGMENT + normalizedBucket() + "/" + mainObjectPath;
        } catch (FileUploadException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new FileUploadException("Error procesando imagen para Supabase Storage: " + ex.getMessage(), ex);
        }
    }

    @Override
    public String resolveThumbnailUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return imageUrl;
        }
        String trimmed = imageUrl.trim();
        if (trimmed.contains("/thumbs/")) {
            return trimmed;
        }
        if (trimmed.startsWith("/uploads/") || trimmed.contains(PUBLIC_OBJECT_SEGMENT)) {
            int queryIndex = trimmed.indexOf('?');
            String basePart = queryIndex >= 0 ? trimmed.substring(0, queryIndex) : trimmed;
            String queryPart = queryIndex >= 0 ? trimmed.substring(queryIndex) : "";
            int lastSlash = basePart.lastIndexOf('/');
            if (lastSlash > 0) {
                return basePart.substring(0, lastSlash) + "/thumbs" + basePart.substring(lastSlash) + queryPart;
            }
        }
        return trimmed;
    }

    @Override
    public boolean deleteFileAndThumbnail(String fileUrl) {
        if (!isConfigured() || fileUrl == null || fileUrl.isBlank()) {
            return false;
        }
        String objectPath = extractObjectPath(fileUrl);
        if (objectPath == null || objectPath.isBlank()) {
            return false;
        }
        boolean mainDeleted = deleteObject(objectPath);
        int lastSlash = objectPath.lastIndexOf('/');
        if (lastSlash >= 0) {
            String dir = objectPath.substring(0, lastSlash);
            String filename = objectPath.substring(lastSlash + 1);
            deleteObject((dir.isEmpty() ? "" : dir + "/") + "thumbs/" + filename);
        }
        return mainDeleted;
    }

    private void uploadObject(String objectPath, byte[] bytes, String mimeType) {
        String targetUrl = normalizedBaseUrl() + "/storage/v1/object/" + normalizedBucket() + "/" + objectPath;
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .header("Content-Type", mimeType)
                    .header("x-upsert", "true")
                    .timeout(Duration.ofSeconds(20))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bytes));
            applyAuthHeaders(builder);

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new FileUploadException("Supabase Storage rechazó la carga (HTTP "
                        + response.statusCode() + "): " + response.body());
            }
        } catch (FileUploadException ex) {
            throw ex;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new FileUploadException("Carga interrumpida hacia Supabase Storage.", ex);
        } catch (IOException ex) {
            throw new FileUploadException("Error de conexión con Supabase Storage: " + ex.getMessage(), ex);
        }
    }

    private boolean deleteObject(String objectPath) {
        String targetUrl = normalizedBaseUrl() + "/storage/v1/object/" + normalizedBucket() + "/" + objectPath;
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .timeout(Duration.ofSeconds(15))
                    .DELETE();
            applyAuthHeaders(builder);

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException ex) {
            log.warn("No se pudo eliminar {} en Supabase Storage: {}", objectPath, ex.getMessage());
            return false;
        }
    }

    private void applyAuthHeaders(HttpRequest.Builder builder) {
        String trimmedKey = serviceKey.trim();
        builder.header("apikey", trimmedKey);
        if (isLegacyJwtKey(trimmedKey)) {
            builder.header("Authorization", "Bearer " + trimmedKey);
        }
    }

    static boolean isLegacyJwtKey(String key) {
        return key != null && !key.trim().startsWith("sb_secret_");
    }

    private String extractObjectPath(String fileUrl) {
        String marker = PUBLIC_OBJECT_SEGMENT + normalizedBucket() + "/";
        int idx = fileUrl.indexOf(marker);
        if (idx < 0) {
            return null;
        }
        String rest = fileUrl.substring(idx + marker.length());
        int queryIdx = rest.indexOf('?');
        return queryIdx >= 0 ? rest.substring(0, queryIdx) : rest;
    }

    private boolean isConfigured() {
        return supabaseUrl != null && !supabaseUrl.isBlank()
                && serviceKey != null && !serviceKey.isBlank();
    }

    private void ensureConfigured() {
        if (!isConfigured()) {
            throw new FileUploadException(
                    "Supabase Storage no está configurado. Define SUPABASE_URL y SUPABASE_SERVICE_ROLE_KEY.");
        }
    }

    private String normalizedBaseUrl() {
        return supabaseUrl.trim().replaceAll("/+$", "");
    }

    private String normalizedBucket() {
        return (bucket == null || bucket.isBlank()) ? "ecopizza-uploads" : bucket.trim();
    }
}
