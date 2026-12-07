package com.smartplacement.common.response;

public class InvalidPageRequestException extends RuntimeException {

    public InvalidPageRequestException() {
        super("page must be zero or greater and size must be between 1 and 100");
    }
}
