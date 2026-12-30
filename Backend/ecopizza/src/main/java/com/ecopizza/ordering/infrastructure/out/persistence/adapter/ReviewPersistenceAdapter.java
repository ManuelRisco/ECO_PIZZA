package com.ecopizza.ordering.infrastructure.out.persistence.adapter;

import com.ecopizza.ordering.domain.model.Review;
import com.ecopizza.ordering.domain.port.out.ReviewRepositoryPort;
import com.ecopizza.ordering.infrastructure.out.persistence.mapper.ReviewPersistenceMapper;
import com.ecopizza.ordering.infrastructure.out.persistence.repository.ReviewJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class ReviewPersistenceAdapter implements ReviewRepositoryPort {

    private final ReviewJpaRepository reviewJpaRepository;

    public ReviewPersistenceAdapter(ReviewJpaRepository reviewJpaRepository) {
        this.reviewJpaRepository = reviewJpaRepository;
    }

    @Override
    public List<Review> findAll() {
        return reviewJpaRepository.findAll().stream().map(ReviewPersistenceMapper::toDomain).toList();
    }

    @Override
    public Optional<Review> findById(Integer id) {
        return reviewJpaRepository.findById(id).map(ReviewPersistenceMapper::toDomain);
    }

    @Override
    public List<Review> findByOrderId(Integer orderId) {
        return reviewJpaRepository.findByOrderId(orderId).stream().map(ReviewPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<Review> findByUserId(Integer userId) {
        return reviewJpaRepository.findByUserId(userId).stream().map(ReviewPersistenceMapper::toDomain).toList();
    }

    @Override
    public Review save(Review review) {
        return ReviewPersistenceMapper.toDomain(
                reviewJpaRepository.save(ReviewPersistenceMapper.toEntity(review)));
    }
}
