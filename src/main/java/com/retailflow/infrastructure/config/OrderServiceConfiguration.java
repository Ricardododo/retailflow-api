package com.retailflow.infrastructure.config;

import com.retailflow.application.port.in.GetCustomerByIdUseCase;
import com.retailflow.application.port.in.GetInventoryUseCase;
import com.retailflow.application.port.in.GetProductByIdUseCase;
import com.retailflow.application.port.in.RegisterOutboundStockUseCase;
import com.retailflow.application.port.out.OrderRepositoryPort;
import com.retailflow.application.service.OrderService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OrderServiceConfiguration {

    @Bean
    @ConditionalOnBean(OrderRepositoryPort.class)
    public OrderService orderService(
            OrderRepositoryPort orderRepositoryPort,
            GetCustomerByIdUseCase getCustomerByIdUseCase,
            GetProductByIdUseCase getProductByIdUseCase,
            GetInventoryUseCase getInventoryUseCase,
            RegisterOutboundStockUseCase registerOutboundStockUseCase
    ) {
        return new OrderService(
                orderRepositoryPort,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }
}
