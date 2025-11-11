package com.example.apiguidelines.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for creating a new user.
 * Demonstrates comprehensive validation annotations.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request object for creating a new user")
public class CreateUserRequest {

    @Schema(
        description = "Desired username (3-50 characters, alphanumeric with underscore/hyphen)",
        example = "john_doe",
        required = true,
        minLength = 3,
        maxLength = 50,
        pattern = "^[a-zA-Z0-9_-]+$"
    )
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    @Pattern(
        regexp = "^[a-zA-Z0-9_-]+$",
        message = "Username can only contain letters, numbers, underscore and hyphen"
    )
    private String username;

    @Schema(
        description = "User's email address",
        example = "john.doe@example.com",
        required = true,
        format = "email"
    )
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @Schema(
        description = "User's password (min 8 characters, must contain uppercase, lowercase, digit, and special character)",
        example = "SecurePass123!",
        required = true,
        minLength = 8,
        maxLength = 100,
        format = "password"
    )
    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @Pattern(
        regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=]).*$",
        message = "Password must contain at least one digit, one lowercase, one uppercase, and one special character"
    )
    private String password;

    @Schema(
        description = "User's full name",
        example = "John Doe",
        maxLength = 100
    )
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    private String fullName;

    @Schema(
        description = "User's age",
        example = "30",
        required = true,
        minimum = "18",
        maximum = "150"
    )
    @NotNull(message = "Age is required")
    @Min(value = 18, message = "Age must be at least 18")
    @Max(value = 150, message = "Age must be less than 150")
    private Integer age;
}
