package com.retailflow.application.exception;

public class DuplicateCategoryNameException extends IllegalArgumentException {

    public DuplicateCategoryNameException(String message) {
        super(message);
    }
}
