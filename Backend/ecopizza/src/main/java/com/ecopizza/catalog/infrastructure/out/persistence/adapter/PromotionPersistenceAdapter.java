package com.ecopizza.catalog.infrastructure.out.persistence.adapter;

import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.catalog.domain.port.out.PromotionRepositoryPort;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PromotionJpaEntity;
import com.ecopizza.catalog.infrastructure.out.persistence.mapper.PromotionPersistenceMapper;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.PromotionJpaRepository;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class PromotionPersistenceAdapter implements PromotionRepositoryPort {

    private final PromotionJpaRepository promotionJpaRepository;

    public PromotionPersistenceAdapter(PromotionJpaRepository promotionJpaRepository) {
        this.promotionJpaRepository = promotionJpaRepository;
    }

    @Override
    public List<Promotion> findAll() {
        return promotionJpaRepository.findAll().stream()
                .map(PromotionPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Promotion> findByDeletedAtIsNull() {
        return promotionJpaRepository.findByDeletedAtIsNull().stream()
                .map(PromotionPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public PageResult<Promotion> findAll(PageQuery query) {
        Page<PromotionJpaEntity> page = promotionJpaRepository.findAll(PageRequest.of(query.page(), query.size()));
        return toPageResult(page);
    }

    @Override
    public PageResult<Promotion> findByDeletedAtIsNull(PageQuery query) {
        Page<PromotionJpaEntity> page = promotionJpaRepository.findByDeletedAtIsNull(PageRequest.of(query.page(), query.size()));
        return toPageResult(page);
    }

    @Override
    public List<Promotion> findActivePromotions(LocalDateTime now) {
        return promotionJpaRepository.findActivePromotions(now).stream()
                .map(PromotionPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public PageResult<Promotion> findActivePromotions(LocalDateTime now, PageQuery query) {
        Page<PromotionJpaEntity> page = promotionJpaRepository.findActivePromotions(
                now, PageRequest.of(query.page(), query.size()));
        return toPageResult(page);
    }

    @Override
    public List<Promotion> findActivePromotionsByType(LocalDateTime now, Promotion.ApplicableTo applicableTo) {
        return promotionJpaRepository.findActivePromotionsByType(now, applicableTo).stream()
                .map(PromotionPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Promotion> findExpiringPromotions(LocalDateTime now, LocalDateTime futureDate) {
        return promotionJpaRepository.findExpiringPromotions(now, futureDate).stream()
                .map(PromotionPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Promotion> findById(Integer id) {
        return promotionJpaRepository.findById(id).map(PromotionPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Promotion> findByCode(String code) {
        return promotionJpaRepository.findByCode(code).map(PromotionPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Promotion> findByCodeAndDeletedAtIsNull(String code) {
        return promotionJpaRepository.findByCodeAndDeletedAtIsNull(code).map(PromotionPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Promotion> findByCodeAndDeletedAtIsNullForUpdate(String code) {
        return promotionJpaRepository.findByCodeAndDeletedAtIsNullForUpdate(code).map(PromotionPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByCodeAndDeletedAtIsNull(String code) {
        return promotionJpaRepository.existsByCodeAndDeletedAtIsNull(code);
    }

    @Override
    public Promotion save(Promotion promotion) {
        return PromotionPersistenceMapper.toDomain(
                promotionJpaRepository.save(PromotionPersistenceMapper.toEntity(promotion)));
    }

    private PageResult<Promotion> toPageResult(Page<PromotionJpaEntity> page) {
        return PageResult.of(
                page.getContent().stream().map(PromotionPersistenceMapper::toDomain).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements()
        );
    }
}
