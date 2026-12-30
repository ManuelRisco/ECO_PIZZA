package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.domain.model.Order;

public interface CheckoutOrderUseCase {

    Order checkout(CheckoutRequestDTO req);
}
