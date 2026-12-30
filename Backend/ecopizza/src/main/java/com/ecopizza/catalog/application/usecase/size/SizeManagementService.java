package com.ecopizza.catalog.application.usecase.size;

import com.ecopizza.catalog.application.port.in.SizeManagementUseCase;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.domain.port.out.SizeRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class SizeManagementService implements SizeManagementUseCase {

    private static final String CACHE_SIZES = "sizes";
    private static final String CACHE_PIZZAS = "pizzas";
    private static final List<String> AFFECTED_CACHES = List.of(CACHE_SIZES, CACHE_PIZZAS);

    private final SizeRepositoryPort sizeRepository;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public SizeManagementService(SizeRepositoryPort sizeRepository,
                                 TransactionPort transactionPort,
                                 CachePort cachePort) {
        this.sizeRepository = sizeRepository;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    @Override
    public List<Size> listarSizes() {
        return cachePort.getOrCompute(CACHE_SIZES, "all",
                () -> transactionPort.executeReadOnly(sizeRepository::findByDeletedAtIsNull));
    }

    @Override
    public List<Size> listarSizes(boolean includeDeleted) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? sizeRepository.findAll()
                : sizeRepository.findByDeletedAtIsNull());
    }

    @Override
    public Optional<Size> obtenerPorId(Integer id) {
        return transactionPort.executeReadOnly(() -> sizeRepository.findById(id));
    }

    @Override
    public Size crearSize(Size size) {
        Size saved = transactionPort.executeInTransaction(() -> {
            if (sizeRepository.existsByNameAndDeletedAtIsNull(size.getName())) {
                throw new IllegalArgumentException("Ya existe un tamaño con ese nombre");
            }
            size.validatePricing();

            Optional<Size> softDeleted = sizeRepository.findByName(size.getName());
            if (softDeleted.isPresent()) {
                Size existing = softDeleted.get();
                existing.restore();
                existing.setExtraCost(size.getExtraCost());
                existing.setRecipeMultiplier(size.getRecipeMultiplier());
                existing.setStockQuantity(size.getStockQuantity() != null ? size.getStockQuantity() : 0);
                existing.setMinStock(size.getMinStock() != null ? size.getMinStock() : 0);
                existing.setDescription(size.getDescription());
                existing.setDisplayOrder(size.getDisplayOrder());
                return sizeRepository.save(existing);
            }

            if (size.getStockQuantity() == null) size.setStockQuantity(0);
            if (size.getMinStock() == null) size.setMinStock(0);
            return sizeRepository.save(size);
        });
        cachePort.evictAll(AFFECTED_CACHES);
        return saved;
    }

    @Override
    public Size actualizarSize(Integer id, Size size) {
        Size saved = transactionPort.executeInTransaction(() -> {
            Size existingSize = sizeRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Size no encontrado"));

            if (!existingSize.getName().equals(size.getName())
                    && sizeRepository.existsByNameAndDeletedAtIsNull(size.getName())) {
                throw new IllegalArgumentException("Ya existe un tamaño con ese nombre");
            }

            size.validatePricing();

            existingSize.setName(size.getName());
            existingSize.setExtraCost(size.getExtraCost());
            if (size.getRecipeMultiplier() != null && size.getRecipeMultiplier().compareTo(BigDecimal.ZERO) > 0) {
                existingSize.setRecipeMultiplier(size.getRecipeMultiplier());
            }
            if (size.getStockQuantity() != null) {
                existingSize.setStockQuantity(size.getStockQuantity());
            }
            if (size.getMinStock() != null) {
                existingSize.setMinStock(size.getMinStock());
            }
            existingSize.setDescription(size.getDescription());
            existingSize.setDisplayOrder(size.getDisplayOrder());
            if (size.getDeletedAt() != null) {
                existingSize.setDeletedAt(size.getDeletedAt());
            }

            return sizeRepository.save(existingSize);
        });
        cachePort.evictAll(AFFECTED_CACHES);
        return saved;
    }

    @Override
    public void eliminarSize(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            Optional<Size> sizeOpt = sizeRepository.findById(id);
            if (sizeOpt.isEmpty()) {
                throw new IllegalArgumentException("Size no encontrado");
            }
            Size size = sizeOpt.get();
            size.softDelete();
            sizeRepository.save(size);
        });
        cachePort.evictAll(AFFECTED_CACHES);
    }

    @Override
    public boolean restaurarSize(Integer id) {
        boolean restored = transactionPort.executeInTransaction(() -> {
            Optional<Size> sizeOpt = sizeRepository.findById(id);
            if (sizeOpt.isEmpty()) {
                return false;
            }
            Size size = sizeOpt.get();
            size.restore();
            sizeRepository.save(size);
            return true;
        });
        if (restored) {
            cachePort.evictAll(AFFECTED_CACHES);
        }
        return restored;
    }
}
