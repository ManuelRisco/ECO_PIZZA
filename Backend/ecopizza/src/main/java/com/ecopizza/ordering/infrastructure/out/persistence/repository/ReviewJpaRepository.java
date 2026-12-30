package com.ecopizza.ordering.infrastructure.out.persistence.repository;

import com.ecopizza.ordering.infrastructure.out.persistence.entity.ReviewJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewJpaRepository extends JpaRepository<ReviewJpaEntity, Integer> {
    List<ReviewJpaEntity> findByOrderId(Integer orderId);

    List<ReviewJpaEntity> findByUserId(Integer userId);
}
