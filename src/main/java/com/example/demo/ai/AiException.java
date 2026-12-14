package com.example.demo.ai;

import org.springframework.http.HttpStatus;

/** Error carrying the HTTP status to return. */
public class AiException extends RuntimeException {
    private final HttpStatus status;

    public AiException(HttpStatus status, String message) { super(message); this.status = status; }
    public AiException(HttpStatus status, String message, Throwable cause) { super(message, cause); this.status = status; }

    public HttpStatus getStatus() { return status; }
}
