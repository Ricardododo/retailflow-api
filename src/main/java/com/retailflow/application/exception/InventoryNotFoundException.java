package com.retailflow.application.exception;

public class InventoryNotFoundException extends IllegalArgumentException {

    public InventoryNotFoundException(String message) {
        super(message);
    }
}
