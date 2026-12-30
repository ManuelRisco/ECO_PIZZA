package com.ecopizza.ordering.domain.event;

public record OrderPlacedEvent(Integer orderId, Integer userId) {
}
