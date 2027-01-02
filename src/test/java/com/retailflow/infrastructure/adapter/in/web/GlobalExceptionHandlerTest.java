package com.retailflow.infrastructure.adapter.in.web;

import com.retailflow.application.exception.CustomerNotFoundException;
import com.retailflow.application.exception.InsufficientStockException;
import com.retailflow.application.exception.InvalidInventoryOperationException;
import com.retailflow.application.exception.InventoryNotFoundException;
import com.retailflow.application.exception.OrderNotFoundException;
import com.retailflow.infrastructure.adapter.in.web.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldMapInventoryNotFoundTo404() {
        ResponseEntity<ErrorResponse> response = handler.handleInventoryNotFound(
                new InventoryNotFoundException("Inventory not found")
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().status());
        assertEquals("INVENTORY_NOT_FOUND", response.getBody().code());
        assertEquals("Inventory not found", response.getBody().message());
    }

    @Test
    void shouldMapInsufficientStockTo409() {
        ResponseEntity<ErrorResponse> response = handler.handleInsufficientStock(
                new InsufficientStockException("Insufficient stock for outbound movement")
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(409, response.getBody().status());
        assertEquals("INSUFFICIENT_STOCK", response.getBody().code());
        assertEquals("Insufficient stock for outbound movement", response.getBody().message());
    }

    @Test
    void shouldMapInvalidInventoryOperationTo400() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidInventoryOperation(
                new InvalidInventoryOperationException("Stock adjustment quantity change cannot be zero")
        );

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().status());
        assertEquals("INVALID_INVENTORY_OPERATION", response.getBody().code());
        assertEquals(
                "Stock adjustment quantity change cannot be zero",
                response.getBody().message()
        );
    }

    @Test
    void shouldMapOrderNotFoundTo404() {
        ResponseEntity<ErrorResponse> response = handler.handleOrderNotFound(
                new OrderNotFoundException("Order not found")
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().status());
        assertEquals("ORDER_NOT_FOUND", response.getBody().code());
        assertEquals("Order not found", response.getBody().message());
    }

    @Test
    void shouldMapCustomerNotFoundTo404() {
        ResponseEntity<ErrorResponse> response = handler.handleCustomerNotFound(
                new CustomerNotFoundException("Customer not found")
        );

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().status());
        assertEquals("CUSTOMER_NOT_FOUND", response.getBody().code());
        assertEquals("Customer not found", response.getBody().message());
    }

    @Test
    void shouldMapUnknownResourceTo404() {
        ResponseEntity<ErrorResponse> response = handler.handleNoResourceFound();

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(404, response.getBody().status());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("Resource not found", response.getBody().message());
    }

    @Test
    void shouldMapUnsupportedMethodTo405() {
        ResponseEntity<ErrorResponse> response = handler.handleMethodNotSupported();

        assertEquals(HttpStatus.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals(405, response.getBody().status());
        assertEquals("METHOD_NOT_ALLOWED", response.getBody().code());
        assertEquals("Method not allowed", response.getBody().message());
    }

    @Test
    void shouldMapUnsupportedMediaTypeTo415() {
        ResponseEntity<ErrorResponse> response = handler.handleMediaTypeNotSupported();

        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, response.getStatusCode());
        assertEquals(415, response.getBody().status());
        assertEquals("UNSUPPORTED_MEDIA_TYPE", response.getBody().code());
        assertEquals("Unsupported media type", response.getBody().message());
    }

    @Test
    void shouldMapUnexpectedErrorTo500WithoutExposingInternalDetails() {
        ResponseEntity<ErrorResponse> response = handler.handleUnexpectedError();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(500, response.getBody().status());
        assertEquals("INTERNAL_SERVER_ERROR", response.getBody().code());
        assertEquals("An unexpected error occurred", response.getBody().message());
        assertFalse(response.getBody().message().contains("Exception"));
    }
}
