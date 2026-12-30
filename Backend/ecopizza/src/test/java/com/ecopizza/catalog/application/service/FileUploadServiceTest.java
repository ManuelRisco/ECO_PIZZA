package com.ecopizza.catalog.application.service;

import com.ecopizza.catalog.application.usecase.upload.FileUploadServiceImpl;
import com.ecopizza.catalog.infrastructure.out.storage.LocalFileStorageAdapter;
import com.ecopizza.shared.exception.FileUploadException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests Unitarios: FileUploadService")
class FileUploadServiceTest {

    private LocalFileStorageAdapter storageAdapter;
    private FileUploadServiceImpl fileUploadService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        storageAdapter = new LocalFileStorageAdapter();
        ReflectionTestUtils.setField(storageAdapter, "uploadDir", tempDir.toString());
        ReflectionTestUtils.setField(storageAdapter, "maxWidth", 800);
        ReflectionTestUtils.setField(storageAdapter, "maxHeight", 800);
        ReflectionTestUtils.setField(storageAdapter, "thumbnailWidth", 200);
        ReflectionTestUtils.setField(storageAdapter, "thumbnailHeight", 200);
        storageAdapter.init();
        fileUploadService = new FileUploadServiceImpl(storageAdapter);
    }

    @Test
    @DisplayName("Debe rechazar archivos vacíos")
    void testRechazarArchivoVacio() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.jpg", "image/jpeg", new byte[0]);
        assertThrows(FileUploadException.class, () ->
                fileUploadService.saveFile(new byte[0], emptyFile.getOriginalFilename(),
                        emptyFile.getContentType(), emptyFile.getSize(), "pizzas"));
    }

    @Test
    @DisplayName("Debe rechazar archivos con tipos MIME no permitidos")
    void testRechazarTipoInvalido() throws IOException {
        MockMultipartFile pdfFile = new MockMultipartFile("file", "document.pdf", "application/pdf", "dummy pdf content".getBytes());
        byte[] content = pdfFile.getBytes();
        assertThrows(FileUploadException.class, () ->
                fileUploadService.saveFile(content, pdfFile.getOriginalFilename(),
                        pdfFile.getContentType(), pdfFile.getSize(), "pizzas"));
    }

    @Test
    @DisplayName("Debe guardar y generar URL relativa para una imagen válida")
    void testGuardarImagenValida() throws IOException {
        BufferedImage image = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        byte[] imageBytes = baos.toByteArray();

        MockMultipartFile validFile = new MockMultipartFile("file", "test-pizza.png", "image/png", imageBytes);

        String resultUrl = fileUploadService.saveFile(
                validFile.getBytes(), validFile.getOriginalFilename(),
                validFile.getContentType(), validFile.getSize(), "pizzas");

        assertNotNull(resultUrl);
        assertTrue(resultUrl.contains("/uploads/pizzas/"));
        assertTrue(resultUrl.endsWith(".webp") || resultUrl.endsWith(".png") || resultUrl.endsWith(".jpg"));

        String thumbUrl = fileUploadService.getThumbnailUrl(resultUrl);
        assertNotNull(thumbUrl);
        assertTrue(thumbUrl.contains("/uploads/pizzas/thumbs/"));

        boolean deleted = fileUploadService.deleteFile(resultUrl);
        assertTrue(deleted);
    }

    @Test
    @DisplayName("Debe redimensionar imagen respetando límites")
    void testResizeImage() {
        BufferedImage largeImage = new BufferedImage(1600, 1200, BufferedImage.TYPE_INT_RGB);
        BufferedImage resized = storageAdapter.resizeImage(largeImage, 800, 800);
        assertNotNull(resized);
        assertTrue(resized.getWidth() <= 800);
        assertTrue(resized.getHeight() <= 800);
    }
}
