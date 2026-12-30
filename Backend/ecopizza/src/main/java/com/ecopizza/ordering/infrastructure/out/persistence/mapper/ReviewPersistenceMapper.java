package com.ecopizza.ordering.infrastructure.out.persistence.mapper;

import com.ecopizza.ordering.domain.model.Review;
import com.ecopizza.ordering.infrastructure.out.persistence.entity.ReviewJpaEntity;

public final class ReviewPersistenceMapper {

    private ReviewPersistenceMapper() {
    }

    public static Review toDomain(ReviewJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new Review(
                e.getId(),
                e.getUserId(),
                e.getOrderId(),
                e.getRating(),
                e.getComment(),
                e.getActive(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getDeletedAt()
        );
    }

    public static ReviewJpaEntity toEntity(Review d) {
        if (d == null) {
            return null;
        }
        ReviewJpaEntity e = new ReviewJpaEntity();
        e.setId(d.getId());
        e.setUserId(d.getUserId());
        e.setOrderId(d.getOrderId());
        e.setRating(d.getRating());
        e.setComment(d.getComment());
        e.setActive(d.getActive());
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());
        e.setDeletedAt(d.getDeletedAt());
        return e;
    }
}
