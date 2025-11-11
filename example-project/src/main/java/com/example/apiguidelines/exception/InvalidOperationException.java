package com.example.apiguidelines.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when a requested operation is not valid in the current context.
 * Results in HTTP 400 Bad Request response.
 */
public class InvalidOperationException extends BusinessException {

    public InvalidOperationException(String message) {
        super(message, "INVALID_OPERATION", HttpStatus.BAD_REQUEST);
    }

    public InvalidOperationException(String message, Throwable cause) {
        super(message, "INVALID_OPERATION", HttpStatus.BAD_REQUEST, cause);
    }
}
