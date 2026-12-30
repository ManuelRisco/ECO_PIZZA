package com.ecopizza.ordering.domain.port.out;

import com.ecopizza.ordering.domain.model.Review;

import java.util.List;
import java.util.Optional;

public interface ReviewRepositoryPort {

    List<Review> findAll();

    Optional<Review> findById(Integer id);

    List<Review> findByOrderId(Integer orderId);

    List<Review> findByUserId(Integer userId);

    Review save(Review review);
}
