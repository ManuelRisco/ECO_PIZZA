package com.ecopizza.catalog.infrastructure.out.persistence.repository;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.ExtraJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExtraJpaRepository extends JpaRepository<ExtraJpaEntity, Integer> {

    List<ExtraJpaEntity> findByIsAvailableTrueAndDeletedAtIsNull();

    List<ExtraJpaEntity> findByCategoryAndIsAvailableTrueAndDeletedAtIsNull(Extra.ExtraCategory category);

    List<ExtraJpaEntity> findByCategoryAndDeletedAtIsNull(Extra.ExtraCategory category);

    List<ExtraJpaEntity> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name);

    boolean existsByName(String name);

    List<ExtraJpaEntity> findByDeletedAtIsNullOrderByDisplayOrderAsc();

    Page<ExtraJpaEntity> findByDeletedAtIsNullOrderByDisplayOrderAsc(Pageable pageable);

    Page<ExtraJpaEntity> findByIsAvailableTrueAndDeletedAtIsNullOrderByDisplayOrderAsc(Pageable pageable);

    Page<ExtraJpaEntity> findAllByOrderByDisplayOrderAsc(Pageable pageable);

    Page<ExtraJpaEntity> findByDeletedAtIsNull(Pageable pageable);

    Page<ExtraJpaEntity> findByIsAvailableTrueAndDeletedAtIsNull(Pageable pageable);

    Page<ExtraJpaEntity> findAll(Pageable pageable);

    List<ExtraJpaEntity> findByCategoryAndDeletedAtIsNullOrderByDisplayOrderAsc(Extra.ExtraCategory category);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM ExtraJpaEntity e WHERE e.id = :id")
    Optional<ExtraJpaEntity> findByIdWithLock(@Param("id") Integer id);
}
