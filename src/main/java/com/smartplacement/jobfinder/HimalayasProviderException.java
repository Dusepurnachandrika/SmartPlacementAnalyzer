package com.smartplacement.jobfinder;

import org.springframework.http.HttpStatus;

public class HimalayasProviderException extends RuntimeException {

    private final HttpStatus status;

    public HimalayasProviderException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HimalayasProviderException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
