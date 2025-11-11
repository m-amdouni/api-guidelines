package com.example.apiguidelines.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for updating an existing user.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request object for updating user information")
public class UpdateUserRequest {

    @Schema(
        description = "User's email address",
        example = "john.updated@example.com",
        required = true
    )
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @Schema(
        description = "User's full name",
        example = "John Updated Doe",
        maxLength = 100
    )
    @Size(max = 100, message = "Full name must not exceed 100 characters")
    private String fullName;

    @Schema(
        description = "User's age",
        example = "31",
        required = true,
        minimum = "18",
        maximum = "150"
    )
    @NotNull(message = "Age is required")
    @Min(value = 18, message = "Age must be at least 18")
    @Max(value = 150, message = "Age must be less than 150")
    private Integer age;
}
