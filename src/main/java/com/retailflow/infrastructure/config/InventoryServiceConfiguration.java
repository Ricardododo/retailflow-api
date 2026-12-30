package com.retailflow.infrastructure.config;

import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.application.service.InventoryService;
import com.retailflow.domain.port.out.InventoryRepositoryPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InventoryServiceConfiguration {

    @Bean
    @ConditionalOnBean(InventoryRepositoryPort.class)
    public InventoryService inventoryService(
            InventoryRepositoryPort inventoryRepositoryPort,
            ProductRepositoryPort productRepositoryPort
    ) {
        return new InventoryService(inventoryRepositoryPort, productRepositoryPort);
    }
}
