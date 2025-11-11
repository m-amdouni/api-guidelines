# API Documentation Best Practices

## Overview
Comprehensive API documentation is essential for developer experience. This guide covers OpenAPI/Swagger integration with Spring Boot for automatic API documentation generation.

## OpenAPI 3.0 with SpringDoc

### Dependencies

Add to `pom.xml`:
```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.3.0</version>
</dependency>
```

For Gradle (`build.gradle`):
```gradle
implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:2.3.0'
```

### Configuration

#### Basic Configuration

```java
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("User Management API")
                        .version("v1.0")
                        .description("REST API for user management operations")
                        .contact(new Contact()
                                .name("API Support Team")
                                .email("api-support@example.com")
                                .url("https://example.com/support"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .externalDocs(new ExternalDocumentation()
                        .description("Full Documentation")
                        .url("https://docs.example.com"))
                .addSecurityItem(new SecurityRequirement()
                        .addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")));
    }
}
```

#### Application Properties

```yaml
# application.yml
springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
    enabled: true
    operationsSorter: method
    tagsSorter: alpha
  show-actuator: false
```

### Accessing Documentation

After starting your application:
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/api-docs
- **OpenAPI YAML**: http://localhost:8080/api-docs.yaml

## Controller Documentation

### Basic Controller Annotation

```java
@RestController
@RequestMapping("/api/users")
@Tag(name = "User Management", description = "APIs for managing users")
public class UserController {

    @Operation(
        summary = "Get all users",
        description = "Retrieves a paginated list of all users in the system"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved users",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = PageUserDto.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid pagination parameters",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ErrorResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Invalid or missing authentication token",
            content = @Content
        )
    })
    @GetMapping
    public ResponseEntity<Page<UserDto>> getAllUsers(
            @Parameter(description = "Page number (0-based)", example = "0")
            @RequestParam(defaultValue = "0") Integer page,

            @Parameter(description = "Number of items per page", example = "20")
            @RequestParam(defaultValue = "20") Integer size) {
        // Implementation
    }
}
```

### Documenting CRUD Operations

```java
@RestController
@RequestMapping("/api/users")
@Tag(name = "User Management")
public class UserController {

    @Operation(summary = "Create a new user")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "User created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input data"),
        @ApiResponse(responseCode = "409", description = "User already exists")
    })
    @PostMapping
    public ResponseEntity<UserDto> createUser(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "User creation request",
                required = true,
                content = @Content(schema = @Schema(implementation = CreateUserRequest.class))
            )
            @Valid @RequestBody CreateUserRequest request) {
        // Implementation
    }

    @Operation(summary = "Get user by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User found"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(
            @Parameter(description = "User ID", required = true, example = "1")
            @PathVariable Long id) {
        // Implementation
    }

    @Operation(summary = "Update user")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input data"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    @PutMapping("/{id}")
    public ResponseEntity<UserDto> updateUser(
            @Parameter(description = "User ID", required = true)
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {
        // Implementation
    }

    @Operation(summary = "Delete user")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "User deleted successfully"),
        @ApiResponse(responseCode = "404", description = "User not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @Parameter(description = "User ID", required = true)
            @PathVariable Long id) {
        // Implementation
    }
}
```

## Schema Documentation

### DTO Documentation

```java
@Schema(description = "User data transfer object")
public class UserDto {

    @Schema(description = "Unique user identifier", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Username for authentication", example = "john_doe", required = true)
    private String username;

    @Schema(description = "User's email address", example = "john.doe@example.com", required = true)
    private String email;

    @Schema(description = "User's full name", example = "John Doe")
    private String fullName;

    @Schema(description = "User's age", example = "30", minimum = "18", maximum = "150")
    private Integer age;

    @Schema(description = "Account status", example = "ACTIVE", allowableValues = {"ACTIVE", "INACTIVE", "SUSPENDED"})
    private String status;

    @Schema(description = "Account creation timestamp", example = "2025-11-11T10:30:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime createdAt;

    @Schema(description = "Last update timestamp", example = "2025-11-11T15:45:00", accessMode = Schema.AccessMode.READ_ONLY)
    private LocalDateTime updatedAt;

    // Getters and setters
}
```

### Request Documentation

```java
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
    @NotBlank
    @Size(min = 3, max = 50)
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$")
    private String username;

    @Schema(
        description = "User's email address",
        example = "john.doe@example.com",
        required = true,
        format = "email"
    )
    @NotBlank
    @Email
    private String email;

    @Schema(
        description = "User's password (min 8 characters, must contain uppercase, lowercase, digit, and special character)",
        example = "SecurePass123!",
        required = true,
        minLength = 8,
        maxLength = 100,
        format = "password"
    )
    @NotBlank
    @Size(min = 8, max = 100)
    private String password;

    // Getters and setters
}
```

### Enum Documentation

```java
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
```

## Error Response Documentation

```java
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

    @Schema(description = "List of validation errors")
    private List<FieldError> errors;

    @Schema(description = "Request path that caused the error", example = "/api/users")
    private String path;

    // Nested class
    @Schema(description = "Field-level validation error")
    public static class FieldError {
        @Schema(description = "Field name that failed validation", example = "username")
        private String field;

        @Schema(description = "Rejected value", example = "ab")
        private Object rejectedValue;

        @Schema(description = "Validation error message", example = "Username must be between 3 and 50 characters")
        private String message;

        // Getters and setters
    }

    // Getters and setters
}
```

## Advanced Features

### Grouping Operations by Tags

```java
@RestController
@RequestMapping("/api")
public class MultiResourceController {

    @Tag(name = "Users")
    @GetMapping("/users")
    public ResponseEntity<List<UserDto>> getUsers() {
        // Implementation
    }

    @Tag(name = "Products")
    @GetMapping("/products")
    public ResponseEntity<List<ProductDto>> getProducts() {
        // Implementation
    }
}
```

### Hidden Operations

Exclude certain endpoints from documentation:

```java
@Operation(hidden = true)
@GetMapping("/internal/health")
public ResponseEntity<String> internalHealth() {
    return ResponseEntity.ok("OK");
}
```

### Deprecated Operations

Mark endpoints as deprecated:

```java
@Operation(
    summary = "Get user by username (Deprecated)",
    description = "Use GET /api/users/{id} instead",
    deprecated = true
)
@Deprecated
@GetMapping("/users/by-username/{username}")
public ResponseEntity<UserDto> getUserByUsername(@PathVariable String username) {
    // Implementation
}
```

### Examples in Documentation

```java
@Schema(description = "User address information")
public class AddressDto {

    @Schema(
        description = "Street address",
        example = "123 Main Street"
    )
    private String street;

    @Schema(
        description = "City name",
        examples = {
            @ExampleObject(name = "US City", value = "New York"),
            @ExampleObject(name = "EU City", value = "London")
        }
    )
    private String city;

    // Other fields
}
```

## Customizing Documentation

### Custom Operation Responses

```java
@Operation(summary = "Upload user profile picture")
@ApiResponse(
    responseCode = "200",
    description = "Profile picture uploaded successfully",
    content = @Content(
        mediaType = "application/json",
        examples = @ExampleObject(
            name = "Success",
            value = """
                {
                    "message": "Profile picture uploaded successfully",
                    "imageUrl": "https://example.com/images/user123.jpg"
                }
                """
        )
    )
)
@PostMapping("/{id}/profile-picture")
public ResponseEntity<UploadResponse> uploadProfilePicture(
        @PathVariable Long id,
        @RequestParam("file") MultipartFile file) {
    // Implementation
}
```

### Headers Documentation

```java
@Operation(summary = "Get user with custom tracking")
@Parameter(
    name = "X-Request-ID",
    in = ParameterIn.HEADER,
    description = "Request tracking ID",
    required = false,
    schema = @Schema(type = "string"),
    example = "550e8400-e29b-41d4-a716-446655440000"
)
@GetMapping("/{id}")
public ResponseEntity<UserDto> getUserById(
        @PathVariable Long id,
        @RequestHeader(value = "X-Request-ID", required = false) String requestId) {
    // Implementation
}
```

## Best Practices

### 1. Document All Public APIs
Every public endpoint should have:
- `@Operation` with summary and description
- `@ApiResponses` for all possible response codes
- `@Parameter` descriptions for all parameters
- `@Schema` descriptions for request/response bodies

### 2. Provide Realistic Examples
```java
@Schema(description = "User ID", example = "12345")  // Good
@Schema(description = "User ID", example = "1")      // Less helpful
```

### 3. Use Consistent Response Codes
```java
// Standard success codes
200 - OK (GET, PUT, PATCH)
201 - Created (POST)
204 - No Content (DELETE)

// Standard error codes
400 - Bad Request
401 - Unauthorized
403 - Forbidden
404 - Not Found
409 - Conflict
500 - Internal Server Error
```

### 4. Document Security Requirements
```java
@Operation(
    summary = "Delete user",
    security = @SecurityRequirement(name = "bearerAuth")
)
@DeleteMapping("/{id}")
public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
    // Implementation
}
```

### 5. Keep Documentation Up-to-Date
- Update docs when changing APIs
- Review during code reviews
- Automate doc generation in CI/CD

### 6. Group Related Endpoints
```java
@Tag(name = "User Management", description = "User CRUD operations")
@Tag(name = "Authentication", description = "Login and token management")
```

## Testing Documentation

### Manual Testing
1. Start application
2. Navigate to http://localhost:8080/swagger-ui.html
3. Verify all endpoints are documented
4. Test endpoints through Swagger UI

### Automated Testing
```java
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldGenerateOpenApiDocs() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").value("3.0.1"))
                .andExpect(jsonPath("$.info.title").exists())
                .andExpect(jsonPath("$.paths").isMap());
    }

    @Test
    void shouldDocumentUserEndpoints() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/users']").exists())
                .andExpect(jsonPath("$.paths['/api/users'].get").exists())
                .andExpect(jsonPath("$.paths['/api/users'].post").exists());
    }
}
```

## Documentation Checklist

- [ ] Add SpringDoc OpenAPI dependency
- [ ] Configure OpenAPI info (title, version, description)
- [ ] Configure security schemes if applicable
- [ ] Add `@Tag` to controller classes
- [ ] Add `@Operation` to all public endpoints
- [ ] Add `@ApiResponses` with all response codes
- [ ] Add `@Parameter` descriptions to path/query params
- [ ] Add `@Schema` to all DTOs with descriptions and examples
- [ ] Document error responses
- [ ] Add examples for complex requests/responses
- [ ] Mark deprecated endpoints with `@Deprecated`
- [ ] Hide internal endpoints with `hidden = true`
- [ ] Test documentation in Swagger UI
- [ ] Keep documentation updated with code changes
