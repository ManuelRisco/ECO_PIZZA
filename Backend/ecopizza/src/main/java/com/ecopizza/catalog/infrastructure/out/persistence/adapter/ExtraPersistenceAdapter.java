package com.ecopizza.catalog.infrastructure.out.persistence.adapter;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.port.out.ExtraRepositoryPort;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.ExtraJpaEntity;
import com.ecopizza.catalog.infrastructure.out.persistence.mapper.ExtraPersistenceMapper;
import com.ecopizza.catalog.infrastructure.out.persistence.repository.ExtraJpaRepository;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class ExtraPersistenceAdapter implements ExtraRepositoryPort {

    private final ExtraJpaRepository extraJpaRepository;

    public ExtraPersistenceAdapter(ExtraJpaRepository extraJpaRepository) {
        this.extraJpaRepository = extraJpaRepository;
    }

    @Override
    public List<Extra> findAll() {
        return extraJpaRepository.findAll().stream()
                .map(ExtraPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Extra> findByDeletedAtIsNullOrderByDisplayOrderAsc() {
        return extraJpaRepository.findByDeletedAtIsNullOrderByDisplayOrderAsc().stream()
                .map(ExtraPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public PageResult<Extra> findAllOrderByDisplayOrderAsc(PageQuery query) {
        Page<ExtraJpaEntity> page = extraJpaRepository.findAllByOrderByDisplayOrderAsc(
                PageRequest.of(query.page(), query.size()));
        return toPageResult(page);
    }

    @Override
    public PageResult<Extra> findByDeletedAtIsNullOrderByDisplayOrderAsc(PageQuery query) {
        Page<ExtraJpaEntity> page = extraJpaRepository.findByDeletedAtIsNullOrderByDisplayOrderAsc(
                PageRequest.of(query.page(), query.size()));
        return toPageResult(page);
    }

    @Override
    public List<Extra> findByIsAvailableTrueAndDeletedAtIsNull() {
        return extraJpaRepository.findByIsAvailableTrueAndDeletedAtIsNull().stream()
                .map(ExtraPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public PageResult<Extra> findByIsAvailableTrueAndDeletedAtIsNullOrderByDisplayOrderAsc(PageQuery query) {
        Page<ExtraJpaEntity> page = extraJpaRepository.findByIsAvailableTrueAndDeletedAtIsNullOrderByDisplayOrderAsc(
                PageRequest.of(query.page(), query.size()));
        return toPageResult(page);
    }

    @Override
    public List<Extra> findByCategoryAndDeletedAtIsNullOrderByDisplayOrderAsc(Extra.ExtraCategory category) {
        return extraJpaRepository.findByCategoryAndDeletedAtIsNullOrderByDisplayOrderAsc(category).stream()
                .map(ExtraPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Extra> findByCategoryAndIsAvailableTrueAndDeletedAtIsNull(Extra.ExtraCategory category) {
        return extraJpaRepository.findByCategoryAndIsAvailableTrueAndDeletedAtIsNull(category).stream()
                .map(ExtraPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public List<Extra> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name) {
        return extraJpaRepository.findByNameContainingIgnoreCaseAndDeletedAtIsNull(name).stream()
                .map(ExtraPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Extra> findById(Integer id) {
        return extraJpaRepository.findById(id).map(ExtraPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Extra> findByIdWithLock(Integer id) {
        return extraJpaRepository.findByIdWithLock(id).map(ExtraPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByName(String name) {
        return extraJpaRepository.existsByName(name);
    }

    @Override
    public Extra save(Extra extra) {
        return ExtraPersistenceMapper.toDomain(
                extraJpaRepository.save(ExtraPersistenceMapper.toEntity(extra)));
    }

    private PageResult<Extra> toPageResult(Page<ExtraJpaEntity> page) {
        return PageResult.of(
                page.getContent().stream().map(ExtraPersistenceMapper::toDomain).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements()
        );
    }
}
