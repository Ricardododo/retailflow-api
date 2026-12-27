package com.retailflow.application.exception;

public class DuplicateProductSkuException extends IllegalArgumentException {

    public DuplicateProductSkuException(String message) {
        super(message);
    }
}
