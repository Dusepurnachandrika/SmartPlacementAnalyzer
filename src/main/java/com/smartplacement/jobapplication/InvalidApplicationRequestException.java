package com.smartplacement.jobapplication;

public class InvalidApplicationRequestException extends RuntimeException {

    public InvalidApplicationRequestException(String message) {
        super(message);
    }
}
