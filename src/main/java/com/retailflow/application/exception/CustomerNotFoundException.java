package com.retailflow.application.exception;

public class CustomerNotFoundException extends IllegalArgumentException {

    public CustomerNotFoundException(String message) {
        super(message);
    }
}
