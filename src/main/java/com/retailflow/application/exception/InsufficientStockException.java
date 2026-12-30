package com.retailflow.application.exception;

public class InsufficientStockException extends IllegalArgumentException {

    public InsufficientStockException(String message) {
        super(message);
    }
}
