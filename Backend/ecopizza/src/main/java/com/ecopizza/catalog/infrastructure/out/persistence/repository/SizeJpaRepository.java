package com.ecopizza.catalog.infrastructure.out.persistence.repository;

import com.ecopizza.catalog.infrastructure.out.persistence.entity.SizeJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SizeJpaRepository extends JpaRepository<SizeJpaEntity, Integer> {
    boolean existsByNameAndDeletedAtIsNull(String name);
    List<SizeJpaEntity> findByDeletedAtIsNull();
    Optional<SizeJpaEntity> findByName(String name);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SizeJpaEntity s WHERE s.id = :id")
    Optional<SizeJpaEntity> findByIdWithLock(@Param("id") Integer id);
}
