package com.example.apiguidelines.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for user data.
 * Never includes sensitive information like passwords.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "User data transfer object")
public class UserDto {

    @Schema(
        description = "Unique user identifier",
        example = "1",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long id;

    @Schema(
        description = "Username for authentication",
        example = "john_doe",
        required = true
    )
    private String username;

    @Schema(
        description = "User's email address",
        example = "john.doe@example.com",
        required = true
    )
    private String email;

    @Schema(
        description = "User's full name",
        example = "John Doe"
    )
    private String fullName;

    @Schema(
        description = "User's age",
        example = "30",
        minimum = "18",
        maximum = "150"
    )
    private Integer age;

    @Schema(
        description = "Account status",
        example = "ACTIVE",
        allowableValues = {"ACTIVE", "INACTIVE", "SUSPENDED", "PENDING_VERIFICATION"}
    )
    private String status;

    @Schema(
        description = "Account creation timestamp",
        example = "2025-11-11T10:30:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDateTime createdAt;

    @Schema(
        description = "Last update timestamp",
        example = "2025-11-11T15:45:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDateTime updatedAt;
}
