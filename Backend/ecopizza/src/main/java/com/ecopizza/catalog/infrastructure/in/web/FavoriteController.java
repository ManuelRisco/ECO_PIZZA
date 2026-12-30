package com.ecopizza.catalog.infrastructure.in.web;

import com.ecopizza.catalog.application.dto.FavoriteDTO;
import com.ecopizza.catalog.application.port.in.FavoriteManagementUseCase;
import com.ecopizza.catalog.domain.model.Favorite;
import com.ecopizza.catalog.domain.model.FavoriteId;
import com.ecopizza.shared.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import com.ecopizza.shared.api.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    private static final String MSG_KEY = "message";

    private final FavoriteManagementUseCase favoriteUseCase;
    
    private final SecurityUtils securityUtils;

    public FavoriteController(FavoriteManagementUseCase favoriteUseCase, SecurityUtils securityUtils) {
        this.favoriteUseCase = favoriteUseCase;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<Object> listarFavorites() {
        // Los CUSTOMER solo pueden ver sus propios favoritos
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }
            
            List<Favorite> favorites = favoriteUseCase.obtenerPorUserId(currentUserId);
            List<FavoriteDTO> favoritesDTO = favorites.stream()
                .map(FavoriteDTO::new)
                .toList();
            return ResponseEntity.ok(ApiResponse.success(favoritesDTO));
        }
        
        // ADMIN puede ver todos
        List<Favorite> favorites = favoriteUseCase.listarFavorites();
        List<FavoriteDTO> favoritesDTO = favorites.stream()
            .map(FavoriteDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(favoritesDTO));
    }

    @GetMapping("/{userId}/{pizzaId}")
    public ResponseEntity<Object> obtenerFavoritePorId(
            @PathVariable("userId") Integer userId, 
            @PathVariable("pizzaId") Integer pizzaId) {
        
        // Validar que el cliente solo pueda ver sus propios favoritos
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null || !userId.equals(currentUserId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(MSG_KEY, "No tienes permiso para ver este favorito"));
            }
        }
        
        FavoriteId id = new FavoriteId(userId, pizzaId);
        Optional<Favorite> favoriteOpt = favoriteUseCase.obtenerPorId(id);
        if (favoriteOpt.isPresent()) {
            FavoriteDTO favoriteDTO = new FavoriteDTO(favoriteOpt.get());
            return ResponseEntity.ok(ApiResponse.success(favoriteDTO));
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(MSG_KEY, "Favorite no encontrado"));
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<Object> obtenerFavoritesPorUserId(@PathVariable("userId") Integer userId) {
        // Validar que el cliente solo pueda ver sus propios favoritos
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null || !userId.equals(currentUserId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of(MSG_KEY, "No tienes permiso para ver estos favoritos"));
            }
        }
        
        List<Favorite> favorites = favoriteUseCase.obtenerPorUserId(userId);
        List<FavoriteDTO> favoritesDTO = favorites.stream()
            .map(FavoriteDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(favoritesDTO));
    }

    @GetMapping("/pizza/{pizzaId}")
    public ResponseEntity<ApiResponse<List<FavoriteDTO>>> obtenerFavoritesPorPizzaId(@PathVariable("pizzaId") Integer pizzaId) {
        List<Favorite> favorites = favoriteUseCase.obtenerPorPizzaId(pizzaId);
        List<FavoriteDTO> favoritesDTO = favorites.stream()
            .map(FavoriteDTO::new)
            .toList();
        return ResponseEntity.ok(ApiResponse.success(favoritesDTO));
    }

    @PostMapping
    public ResponseEntity<Object> crearFavorite(@Valid @RequestBody FavoriteDTO favoriteDTO) {
        try {
            if (!securityUtils.isAdmin()) {
                Integer currentUserId = securityUtils.getCurrentUserId();
                if (currentUserId == null || !currentUserId.equals(favoriteDTO.getUserId())) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of(MSG_KEY, "No puedes agregar favoritos para otros usuarios"));
                }
            }

            FavoriteId id = new FavoriteId(favoriteDTO.getUserId(), favoriteDTO.getPizzaId());
            
            // Verificar si ya existe
            if (favoriteUseCase.obtenerPorId(id).isPresent()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(MSG_KEY, "La pizza ya estÃ¡ en tus favoritos"));
            }
            
            Favorite favorite = new Favorite();
            favorite.setId(id);
            
            Favorite favoriteCreado = favoriteUseCase.crearFavorite(favorite);
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(new FavoriteDTO(favoriteCreado), "Favorito creado exitosamente"));
        } catch (RuntimeException e) { throw e; } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(MSG_KEY, "Error al crear el favorito"));
        }
    }

    @DeleteMapping("/{userId}/{pizzaId}")
    public ResponseEntity<Object> eliminarFavorite(
            @PathVariable("userId") Integer userId, 
            @PathVariable("pizzaId") Integer pizzaId) {
        try {
            // Validar que el cliente solo pueda eliminar sus propios favoritos
            if (!securityUtils.isAdmin()) {
                Integer currentUserId = securityUtils.getCurrentUserId();
                if (currentUserId == null || !userId.equals(currentUserId)) {
                    return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of(MSG_KEY, "No tienes permiso para eliminar este favorito"));
                }
            }
            
            FavoriteId id = new FavoriteId(userId, pizzaId);
            favoriteUseCase.eliminarFavorite(id);
            return ResponseEntity.ok(ApiResponse.success(Map.of(MSG_KEY, "Favorite eliminado correctamente")));
        } catch (RuntimeException e) { throw e; } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(MSG_KEY, e.getMessage()));
        }
    }
}

