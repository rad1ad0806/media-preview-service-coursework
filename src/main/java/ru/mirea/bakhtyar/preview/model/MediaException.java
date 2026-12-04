package ru.mirea.bakhtyar.preview.model;

import org.springframework.http.HttpStatus;

public class MediaException extends RuntimeException {
    private final HttpStatus status;

    public MediaException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() { return status; }
}

