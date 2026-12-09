package com.wiremit.transfers.error;

/** The request conflicts with the resource's current state. Becomes an HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}