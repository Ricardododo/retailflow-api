package com.retailflow.infrastructure.config;

import com.retailflow.application.port.out.CustomerRepositoryPort;
import com.retailflow.application.service.CustomerService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CustomerServiceConfiguration {

    @Bean
    @ConditionalOnBean(CustomerRepositoryPort.class)
    public CustomerService customerService(CustomerRepositoryPort customerRepositoryPort) {
        return new CustomerService(customerRepositoryPort);
    }
}
