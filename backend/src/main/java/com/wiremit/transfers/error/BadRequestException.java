package com.wiremit.transfers.error;

/** The client sent something we can't accept. Becomes an HTTP 400. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}