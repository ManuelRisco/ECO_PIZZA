package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.domain.model.Review;

import java.util.List;
import java.util.Optional;

public interface ReviewManagementUseCase {

    List<Review> listarReviews();

    Optional<Review> obtenerPorId(Integer id);

    List<Review> obtenerPorOrderId(Integer orderId);

    List<Review> obtenerPorUserId(Integer userId);

    Review crearReview(Review review);

    Review actualizarReview(Integer id, Review review);

    void eliminarReview(Integer id);

    Review desactivarReview(Integer id);

    Review activarReview(Integer id);
}
