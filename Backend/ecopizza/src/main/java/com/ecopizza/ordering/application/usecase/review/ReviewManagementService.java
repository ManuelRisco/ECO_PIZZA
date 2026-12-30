package com.ecopizza.ordering.application.usecase.review;

import com.ecopizza.ordering.application.port.in.ReviewManagementUseCase;
import com.ecopizza.ordering.domain.model.Review;
import com.ecopizza.ordering.domain.port.out.ReviewRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class ReviewManagementService implements ReviewManagementUseCase {

    private final ReviewRepositoryPort reviewRepositoryPort;
    private final TransactionPort transactionPort;

    public ReviewManagementService(ReviewRepositoryPort reviewRepositoryPort, TransactionPort transactionPort) {
        this.reviewRepositoryPort = reviewRepositoryPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<Review> listarReviews() {
        return reviewRepositoryPort.findAll();
    }

    @Override
    public Optional<Review> obtenerPorId(Integer id) {
        return reviewRepositoryPort.findById(id);
    }

    @Override
    public List<Review> obtenerPorOrderId(Integer orderId) {
        return reviewRepositoryPort.findByOrderId(orderId);
    }

    @Override
    public List<Review> obtenerPorUserId(Integer userId) {
        return reviewRepositoryPort.findByUserId(userId);
    }

    @Override
    public Review crearReview(Review review) {
        return transactionPort.executeInTransaction(() -> reviewRepositoryPort.save(review));
    }

    @Override
    public Review actualizarReview(Integer id, Review review) {
        return transactionPort.executeInTransaction(() -> {
            Review existingReview = reviewRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Review no encontrado"));
            existingReview.updateContent(review.getRating(), review.getComment());
            return reviewRepositoryPort.save(existingReview);
        });
    }

    @Override
    public void eliminarReview(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            Review review = reviewRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Review no encontrado"));
            review.softDelete();
            reviewRepositoryPort.save(review);
        });
    }

    @Override
    public Review desactivarReview(Integer id) {
        return transactionPort.executeInTransaction(() -> {
            Review review = reviewRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Review no encontrado"));
            review.deactivate();
            return reviewRepositoryPort.save(review);
        });
    }

    @Override
    public Review activarReview(Integer id) {
        return transactionPort.executeInTransaction(() -> {
            Review review = reviewRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Review no encontrado"));
            review.activate();
            return reviewRepositoryPort.save(review);
        });
    }
}
