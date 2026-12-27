package com.retailflow.application.exception;

public class ProductNotFoundException extends IllegalArgumentException{

    public ProductNotFoundException(String message) {
        super(message);
    }
}
