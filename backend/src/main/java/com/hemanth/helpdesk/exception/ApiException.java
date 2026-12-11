package com.hemanth.helpdesk.exception;

import org.springframework.http.HttpStatus;

/** Base class for business errors. The subclass decides the HTTP status. */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
