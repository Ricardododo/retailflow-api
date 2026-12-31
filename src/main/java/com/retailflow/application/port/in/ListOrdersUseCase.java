package com.retailflow.application.port.in;

import com.retailflow.domain.model.Order;

import java.util.List;
import java.util.UUID;

public interface ListOrdersUseCase {

    List<Order> listOrders(UUID companyId);
}
