package com.wiremit.transfers.error;

/** The requested resource doesn't exist. Becomes an HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}