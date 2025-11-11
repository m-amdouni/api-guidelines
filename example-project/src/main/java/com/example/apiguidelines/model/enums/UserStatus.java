package com.example.apiguidelines.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Enum representing the status of a user account.
 */
@Schema(description = "User account status")
public enum UserStatus {

    @Schema(description = "Account is active and operational")
    ACTIVE,

    @Schema(description = "Account is temporarily inactive")
    INACTIVE,

    @Schema(description = "Account has been suspended due to policy violations")
    SUSPENDED,

    @Schema(description = "Account is pending email verification")
    PENDING_VERIFICATION
}
