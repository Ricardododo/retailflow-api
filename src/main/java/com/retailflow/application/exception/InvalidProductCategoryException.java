package com.retailflow.application.exception;

public class InvalidProductCategoryException extends IllegalArgumentException {

    public InvalidProductCategoryException(String message) {
        super(message);
    }
}
