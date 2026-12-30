package com.ecopizza.catalog.application.port.out;

public interface PromotionCustomerHistoryPort {

    long countOrdersByUserId(Integer userId);
}
