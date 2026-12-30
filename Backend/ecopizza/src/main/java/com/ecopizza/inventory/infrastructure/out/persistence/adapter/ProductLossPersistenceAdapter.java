package com.ecopizza.inventory.infrastructure.out.persistence.adapter;

import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.domain.port.out.ProductLossRepositoryPort;
import com.ecopizza.inventory.infrastructure.out.persistence.mapper.ProductLossPersistenceMapper;
import com.ecopizza.inventory.infrastructure.out.persistence.repository.ProductLossJpaRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class ProductLossPersistenceAdapter implements ProductLossRepositoryPort {

    private final ProductLossJpaRepository productLossJpaRepository;

    public ProductLossPersistenceAdapter(ProductLossJpaRepository productLossJpaRepository) {
        this.productLossJpaRepository = productLossJpaRepository;
    }

    @Override
    public ProductLoss save(ProductLoss loss) {
        return ProductLossPersistenceMapper.toDomain(
                productLossJpaRepository.save(ProductLossPersistenceMapper.toEntity(loss)));
    }

    @Override
    public Optional<ProductLoss> findById(Integer id) {
        return productLossJpaRepository.findById(id).map(ProductLossPersistenceMapper::toDomain);
    }

    @Override
    public void delete(ProductLoss loss) {
        if (loss != null && loss.getId() != null) {
            productLossJpaRepository.deleteById(loss.getId());
        } else if (loss != null) {
            productLossJpaRepository.delete(ProductLossPersistenceMapper.toEntity(loss));
        }
    }

    @Override
    public List<ProductLoss> findAll() {
        return productLossJpaRepository.findAll().stream()
                .map(ProductLossPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<ProductLoss> findAllByOrderByLossDateDesc() {
        return productLossJpaRepository.findAllByOrderByLossDateDesc().stream()
                .map(ProductLossPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<ProductLoss> findByLossDateBetweenOrderByLossDateDesc(LocalDateTime start, LocalDateTime end) {
        return productLossJpaRepository.findByLossDateBetweenOrderByLossDateDesc(start, end).stream()
                .map(ProductLossPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<ProductLoss> findByLossDateGreaterThanEqualOrderByLossDateDesc(LocalDateTime start) {
        return productLossJpaRepository.findByLossDateGreaterThanEqualOrderByLossDateDesc(start).stream()
                .map(ProductLossPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<ProductLoss> findByLossDateLessThanEqualOrderByLossDateDesc(LocalDateTime end) {
        return productLossJpaRepository.findByLossDateLessThanEqualOrderByLossDateDesc(end).stream()
                .map(ProductLossPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<ProductLoss> findByOrderId(Integer orderId) {
        return productLossJpaRepository.findByOrderId(orderId).stream()
                .map(ProductLossPersistenceMapper::toDomain).toList();
    }
}
