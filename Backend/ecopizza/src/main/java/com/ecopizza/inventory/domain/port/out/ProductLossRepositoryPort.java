package com.ecopizza.inventory.domain.port.out;

import com.ecopizza.inventory.domain.model.ProductLoss;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ProductLossRepositoryPort {

    ProductLoss save(ProductLoss loss);

    Optional<ProductLoss> findById(Integer id);

    void delete(ProductLoss loss);

    List<ProductLoss> findAll();

    List<ProductLoss> findAllByOrderByLossDateDesc();

    List<ProductLoss> findByLossDateBetweenOrderByLossDateDesc(LocalDateTime start, LocalDateTime end);

    List<ProductLoss> findByLossDateGreaterThanEqualOrderByLossDateDesc(LocalDateTime start);

    List<ProductLoss> findByLossDateLessThanEqualOrderByLossDateDesc(LocalDateTime end);

    List<ProductLoss> findByOrderId(Integer orderId);
}
