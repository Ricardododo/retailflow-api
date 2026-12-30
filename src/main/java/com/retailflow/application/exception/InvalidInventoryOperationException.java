package com.retailflow.application.exception;

public class InvalidInventoryOperationException extends IllegalArgumentException {

    public InvalidInventoryOperationException(String message) {
        super(message);
    }
}
