package com.ecopizza.catalog.application.usecase.extra;

import com.ecopizza.catalog.application.port.in.ExtraManagementUseCase;
import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.port.out.ExtraRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class ExtraManagementService implements ExtraManagementUseCase {

    private static final String CACHE_EXTRAS = "extras";
    private static final String CACHE_EXTRAS_DISPONIBLES = "extrasDisponibles";
    private static final List<String> EXTRA_CACHES = List.of(CACHE_EXTRAS, CACHE_EXTRAS_DISPONIBLES);

    private final ExtraRepositoryPort extraRepository;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public ExtraManagementService(ExtraRepositoryPort extraRepository,
                                  TransactionPort transactionPort,
                                  CachePort cachePort) {
        this.extraRepository = extraRepository;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    @Override
    public List<Extra> listarExtras() {
        return cachePort.getOrCompute(CACHE_EXTRAS, "all",
                () -> transactionPort.executeReadOnly(extraRepository::findByDeletedAtIsNullOrderByDisplayOrderAsc));
    }

    @Override
    public List<Extra> listarExtras(boolean includeDeleted) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? extraRepository.findAll()
                : extraRepository.findByDeletedAtIsNullOrderByDisplayOrderAsc());
    }

    @Override
    public PageResult<Extra> listarExtrasPaginados(boolean includeDeleted, PageQuery query) {
        return transactionPort.executeReadOnly(() -> includeDeleted
                ? extraRepository.findAllOrderByDisplayOrderAsc(query)
                : extraRepository.findByDeletedAtIsNullOrderByDisplayOrderAsc(query));
    }

    @Override
    public List<Extra> listarExtrasDisponibles() {
        return cachePort.getOrCompute(CACHE_EXTRAS_DISPONIBLES, "all",
                () -> transactionPort.executeReadOnly(extraRepository::findByIsAvailableTrueAndDeletedAtIsNull));
    }

    @Override
    public PageResult<Extra> listarExtrasDisponiblesPaginados(PageQuery query) {
        return transactionPort.executeReadOnly(
                () -> extraRepository.findByIsAvailableTrueAndDeletedAtIsNullOrderByDisplayOrderAsc(query));
    }

    @Override
    public List<Extra> listarExtrasPorCategoria(Extra.ExtraCategory category) {
        return transactionPort.executeReadOnly(
                () -> extraRepository.findByCategoryAndDeletedAtIsNullOrderByDisplayOrderAsc(category));
    }

    @Override
    public List<Extra> listarExtrasDisponiblesPorCategoria(Extra.ExtraCategory category) {
        return transactionPort.executeReadOnly(
                () -> extraRepository.findByCategoryAndIsAvailableTrueAndDeletedAtIsNull(category));
    }

    @Override
    public Optional<Extra> obtenerPorId(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return transactionPort.executeReadOnly(() -> extraRepository.findById(id)
                .filter(extra -> extra.getDeletedAt() == null));
    }

    @Override
    public List<Extra> buscarPorNombre(String nombre) {
        return transactionPort.executeReadOnly(
                () -> extraRepository.findByNameContainingIgnoreCaseAndDeletedAtIsNull(nombre));
    }

    @Override
    public Extra crearExtra(Extra extra) {
        Extra saved = transactionPort.executeInTransaction(() -> {
            if (extraRepository.existsByName(extra.getName())) {
                throw new IllegalArgumentException("Ya existe un extra con ese nombre");
            }
            extra.initializeDefaults();
            return extraRepository.save(extra);
        });
        cachePort.evictAll(EXTRA_CACHES);
        return saved;
    }

    @Override
    public Extra actualizarExtra(Integer id, Extra extraActualizado) {
        Extra saved = transactionPort.executeInTransaction(() -> {
            if (id == null) {
                throw new IllegalArgumentException("ID no puede ser null");
            }
            Optional<Extra> extraOpt = extraRepository.findById(id);
            if (extraOpt.isEmpty() || extraOpt.get().getDeletedAt() != null) {
                throw new IllegalArgumentException("Extra no encontrado");
            }

            Extra extra = extraOpt.get();
            if (extraActualizado.getName() != null) {
                extra.setName(extraActualizado.getName());
            }
            extra.setDescription(extraActualizado.getDescription());
            if (extraActualizado.getImageUrl() != null) {
                extra.setImageUrl(extraActualizado.getImageUrl());
            }
            if (extraActualizado.getPrice() != null) {
                extra.setPrice(extraActualizado.getPrice());
            }
            if (extraActualizado.getCategory() != null) {
                extra.setCategory(extraActualizado.getCategory());
            }
            if (extraActualizado.getIsAvailable() != null) {
                extra.setIsAvailable(extraActualizado.getIsAvailable());
            }
            if (extraActualizado.getDisplayOrder() != null) {
                extra.setDisplayOrder(extraActualizado.getDisplayOrder());
            }
            if (extraActualizado.getStockQuantity() != null) {
                extra.setStockQuantity(extraActualizado.getStockQuantity());
            }
            if (extraActualizado.getMinStock() != null) {
                extra.setMinStock(extraActualizado.getMinStock());
            }
            if (extraActualizado.getUnitCost() != null) {
                extra.setUnitCost(extraActualizado.getUnitCost());
            }
            extra.setUpdatedAt(LocalDateTime.now());

            return extraRepository.save(extra);
        });
        cachePort.evictAll(EXTRA_CACHES);
        return saved;
    }

    @Override
    public void eliminarExtra(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            if (id == null) {
                throw new IllegalArgumentException("ID no puede ser null");
            }
            Optional<Extra> extraOpt = extraRepository.findById(id);
            if (extraOpt.isEmpty()) {
                throw new IllegalArgumentException("Extra no encontrado");
            }

            Extra extra = extraOpt.get();
            extra.softDelete();
            extraRepository.save(extra);
        });
        cachePort.evictAll(EXTRA_CACHES);
    }

    @Override
    public Extra cambiarDisponibilidad(Integer id, boolean disponible) {
        Extra saved = transactionPort.executeInTransaction(() -> {
            Optional<Extra> extraOpt = obtenerPorId(id);
            if (extraOpt.isEmpty()) {
                throw new IllegalArgumentException("Extra no encontrado");
            }
            Extra extra = extraOpt.get();
            extra.changeAvailability(disponible);
            return extraRepository.save(extra);
        });
        cachePort.evictAll(EXTRA_CACHES);
        return saved;
    }

    @Override
    public Extra cambiarDisponibilidad(Integer id) {
        Extra saved = transactionPort.executeInTransaction(() -> {
            Optional<Extra> extraOpt = obtenerPorId(id);
            if (extraOpt.isEmpty()) {
                throw new IllegalArgumentException("Extra no encontrado");
            }
            Extra extra = extraOpt.get();
            extra.toggleAvailability();
            return extraRepository.save(extra);
        });
        cachePort.evictAll(EXTRA_CACHES);
        return saved;
    }

    @Override
    public boolean restaurarExtra(Integer id) {
        if (id == null) {
            return false;
        }
        boolean restored = transactionPort.executeInTransaction(() -> {
            Optional<Extra> extraOpt = extraRepository.findById(id);
            if (extraOpt.isEmpty()) {
                return false;
            }
            Extra extra = extraOpt.get();
            extra.restore();
            extraRepository.save(extra);
            return true;
        });
        if (restored) {
            cachePort.evictAll(EXTRA_CACHES);
        }
        return restored;
    }

    @Override
    public boolean existePorNombre(String nombre) {
        return transactionPort.executeReadOnly(() -> extraRepository.existsByName(nombre));
    }
}
