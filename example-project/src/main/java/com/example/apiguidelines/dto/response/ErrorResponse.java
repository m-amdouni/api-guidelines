package com.example.apiguidelines.dto.response;

import com.fasterxml.jackson.annotation.json.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Standard error response structure for all API errors.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standard error response")
public class ErrorResponse {

    @Schema(description = "Timestamp when error occurred", example = "2025-11-11T10:30:00")
    private LocalDateTime timestamp;

    @Schema(description = "HTTP status code", example = "400")
    private int status;

    @Schema(description = "Error type", example = "Bad Request")
    private String error;

    @Schema(description = "Human-readable error message", example = "Validation failed for request")
    private String message;

    @Schema(description = "List of field-level validation errors")
    private List<FieldError> errors;

    @Schema(description = "Request path that caused the error", example = "/api/users")
    private String path;

    @Schema(description = "Unique trace ID for debugging", example = "550e8400-e29b-41d4-a716-446655440000")
    private String traceId;

    /**
     * Represents a field-level validation error.
     */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Schema(description = "Field-level validation error")
    public static class FieldError {

        @Schema(description = "Field name that failed validation", example = "username")
        private String field;

        @Schema(description = "Rejected value", example = "ab")
        private Object rejectedValue;

        @Schema(description = "Validation error message", example = "Username must be between 3 and 50 characters")
        private String message;
    }
}
