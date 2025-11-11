package com.example.apiguidelines.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception thrown when attempting to create a resource that already exists.
 * Results in HTTP 409 Conflict response.
 */
public class ResourceAlreadyExistsException extends BusinessException {

    public ResourceAlreadyExistsException(String resourceName, String identifier) {
        super(
            String.format("%s already exists with identifier: %s", resourceName, identifier),
            "RESOURCE_ALREADY_EXISTS",
            HttpStatus.CONFLICT
        );
    }

    public ResourceAlreadyExistsException(String message) {
        super(message, "RESOURCE_ALREADY_EXISTS", HttpStatus.CONFLICT);
    }
}
