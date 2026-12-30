package com.ecopizza.inventory.application.port.in;

import com.ecopizza.inventory.application.dto.OrderLossCandidateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ProductLossQueryUseCase {

    List<ProductLossDTO> listLosses(LocalDate startDate, LocalDate endDate, String category, String itemType);

    Map<String, Object> getLossesSummary(LocalDate startDate, LocalDate endDate);

    List<OrderLossCandidateDTO> listPullableOrders();
}
