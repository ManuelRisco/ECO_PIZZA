package com.ecopizza.catalog.infrastructure.in.web;

import com.ecopizza.catalog.application.dto.FileUploadResponseDTO;
import com.ecopizza.catalog.application.port.in.FileUploadUseCase;
import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.shared.exception.FileUploadException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/uploads")
public class FileUploadController {

    private final FileUploadUseCase fileUploadUseCase;

    public FileUploadController(FileUploadUseCase fileUploadUseCase) {
        this.fileUploadUseCase = fileUploadUseCase;
    }

    @PostMapping("/pizzas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FileUploadResponseDTO>> uploadPizzaImage(
            @RequestParam("file") MultipartFile file) {
        return uploadImage(file, "pizzas");
    }

    @PostMapping("/extras")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FileUploadResponseDTO>> uploadExtraImage(
            @RequestParam("file") MultipartFile file) {
        return uploadImage(file, "extras");
    }

    private ResponseEntity<ApiResponse<FileUploadResponseDTO>> uploadImage(
            MultipartFile file, String subdirectory) {
        if (file == null || file.isEmpty()) {
            throw new FileUploadException("El archivo est\u00e1 vac\u00edo o no fue proporcionado.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new FileUploadException("Error al leer el archivo enviado: " + e.getMessage(), e);
        }

        String imageUrl = fileUploadUseCase.saveFile(
                bytes, file.getOriginalFilename(), file.getContentType(), file.getSize(), subdirectory);
        String thumbnailUrl = fileUploadUseCase.getThumbnailUrl(imageUrl);

        FileUploadResponseDTO response = new FileUploadResponseDTO(imageUrl, thumbnailUrl);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Imagen subida y redimensionada exitosamente"));
    }

    @DeleteMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteImage(@RequestParam("url") String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            throw new FileUploadException("La URL de la imagen es requerida.");
        }

        boolean deleted = fileUploadUseCase.deleteFile(imageUrl);
        if (deleted) {
            return ResponseEntity.ok(ApiResponse.success(null, "Imagen eliminada correctamente"));
        }
        return ResponseEntity.ok(ApiResponse.success(null, "No se encontr\u00f3 la imagen o ya fue eliminada"));
    }
}
