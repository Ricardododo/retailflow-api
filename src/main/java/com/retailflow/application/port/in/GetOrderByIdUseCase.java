package com.retailflow.application.port.in;

import com.retailflow.domain.model.Order;

import java.util.UUID;

public interface GetOrderByIdUseCase {

    Order getOrderById(UUID companyId, UUID orderId);
}
