package com.retailflow.application.port.in;

import com.retailflow.domain.model.Order;

import java.util.List;
import java.util.UUID;

public interface RegisterOrderUseCase {

    Order registerOrder(
            UUID companyId,
            UUID customerId,
            List<OrderLineRequest> lines
    );
}
