# Error Handling Best Practices

## Overview
Consistent error handling improves API usability and debugging. This guide covers global exception handling using `@ControllerAdvice`, custom business exceptions, and standardized error responses.

## Global Exception Handling with @ControllerAdvice

### Basic ControllerAdvice

```java
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidationException(
            MethodArgumentNotValidException ex,
            WebRequest request) {

        log.error("Validation error: {}", ex.getMessage());

        List<ErrorResponse.FieldError> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new ErrorResponse.FieldError(
                        error.getField(),
                        error.getRejectedValue(),
                        error.getDefaultMessage()))
                .collect(Collectors.toList());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Validation failed for request")
                .errors(fieldErrors)
                .path(((ServletWebRequest) request).getRequest().getRequestURI())
                .build();
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleGenericException(
            Exception ex,
            WebRequest request) {

        log.error("Unexpected error occurred", ex);

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message("An unexpected error occurred")
                .path(((ServletWebRequest) request).getRequest().getRequestURI())
                .build();
    }
}
```

## Standard Error Response

### ErrorResponse DTO

```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {

    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;
    private List<FieldError> errors;
    private String path;
    private String traceId;  // For distributed tracing

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class FieldError {
        private String field;
        private Object rejectedValue;
        private String message;
    }
}
```

### Example Error Response

```json
{
    "timestamp": "2025-11-11T10:30:00",
    "status": 400,
    "error": "Bad Request",
    "message": "Validation failed for request",
    "errors": [
        {
            "field": "username",
            "rejectedValue": "ab",
            "message": "Username must be between 3 and 50 characters"
        },
        {
            "field": "email",
            "rejectedValue": "invalid-email",
            "message": "Email must be valid"
        }
    ],
    "path": "/api/users",
    "traceId": "550e8400-e29b-41d4-a716-446655440000"
}
```

## Custom Business Exceptions

### Exception Hierarchy

```java
// Base business exception
public abstract class BusinessException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus httpStatus;

    public BusinessException(String message, String errorCode, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public BusinessException(String message, String errorCode, HttpStatus httpStatus, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
```

### Specific Business Exceptions

```java
// Resource not found
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String resourceName, String identifier) {
        super(
            String.format("%s not found with identifier: %s", resourceName, identifier),
            "RESOURCE_NOT_FOUND",
            HttpStatus.NOT_FOUND
        );
    }

    public ResourceNotFoundException(String message) {
        super(message, "RESOURCE_NOT_FOUND", HttpStatus.NOT_FOUND);
    }
}

// Resource already exists
public class ResourceAlreadyExistsException extends BusinessException {

    public ResourceAlreadyExistsException(String resourceName, String identifier) {
        super(
            String.format("%s already exists with identifier: %s", resourceName, identifier),
            "RESOURCE_ALREADY_EXISTS",
            HttpStatus.CONFLICT
        );
    }
}

// Invalid operation
public class InvalidOperationException extends BusinessException {

    public InvalidOperationException(String message) {
        super(message, "INVALID_OPERATION", HttpStatus.BAD_REQUEST);
    }
}

// Unauthorized access
public class UnauthorizedAccessException extends BusinessException {

    public UnauthorizedAccessException(String message) {
        super(message, "UNAUTHORIZED_ACCESS", HttpStatus.FORBIDDEN);
    }

    public UnauthorizedAccessException() {
        super("You do not have permission to access this resource",
              "UNAUTHORIZED_ACCESS",
              HttpStatus.FORBIDDEN);
    }
}

// Business rule violation
public class BusinessRuleViolationException extends BusinessException {

    public BusinessRuleViolationException(String message) {
        super(message, "BUSINESS_RULE_VIOLATION", HttpStatus.BAD_REQUEST);
    }
}
```

## Comprehensive Exception Handlers

### Complete ControllerAdvice Implementation

```java
@RestControllerAdvice
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    // Handle custom business exceptions
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException ex,
            WebRequest request) {

        log.error("Business exception: {} - {}", ex.getErrorCode(), ex.getMessage());

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(ex.getHttpStatus().value())
                .error(ex.getHttpStatus().getReasonPhrase())
                .message(ex.getMessage())
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();

        return new ResponseEntity<>(errorResponse, ex.getHttpStatus());
    }

    // Handle validation errors (Bean Validation)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleValidationException(
            MethodArgumentNotValidException ex,
            WebRequest request) {

        log.error("Validation error on request: {}", getRequestPath(request));

        List<ErrorResponse.FieldError> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> new ErrorResponse.FieldError(
                        error.getField(),
                        error.getRejectedValue(),
                        error.getDefaultMessage()))
                .collect(Collectors.toList());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Validation failed")
                .errors(fieldErrors)
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Handle constraint violations (path variable and request param validation)
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleConstraintViolation(
            ConstraintViolationException ex,
            WebRequest request) {

        log.error("Constraint violation: {}", ex.getMessage());

        List<ErrorResponse.FieldError> fieldErrors = ex.getConstraintViolations()
                .stream()
                .map(violation -> new ErrorResponse.FieldError(
                        violation.getPropertyPath().toString(),
                        violation.getInvalidValue(),
                        violation.getMessage()))
                .collect(Collectors.toList());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Constraint violation")
                .errors(fieldErrors)
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Handle missing request parameters
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleMissingParams(
            MissingServletRequestParameterException ex,
            WebRequest request) {

        log.error("Missing request parameter: {}", ex.getParameterName());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message(String.format("Required parameter '%s' is missing", ex.getParameterName()))
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Handle HTTP message not readable (malformed JSON)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            WebRequest request) {

        log.error("Malformed JSON request: {}", ex.getMessage());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Malformed JSON request")
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Handle HTTP method not supported
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public ErrorResponse handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            WebRequest request) {

        log.error("Method not supported: {}", ex.getMethod());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.METHOD_NOT_ALLOWED.value())
                .error(HttpStatus.METHOD_NOT_ALLOWED.getReasonPhrase())
                .message(String.format("Method '%s' is not supported for this endpoint", ex.getMethod()))
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Handle media type not supported
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ErrorResponse handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex,
            WebRequest request) {

        log.error("Media type not supported: {}", ex.getContentType());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value())
                .error(HttpStatus.UNSUPPORTED_MEDIA_TYPE.getReasonPhrase())
                .message(String.format("Media type '%s' is not supported", ex.getContentType()))
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Handle data access exceptions
    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleDataAccessException(
            DataAccessException ex,
            WebRequest request) {

        log.error("Database error occurred", ex);

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message("A database error occurred")
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Handle authentication exceptions
    @ExceptionHandler(AuthenticationException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse handleAuthenticationException(
            AuthenticationException ex,
            WebRequest request) {

        log.error("Authentication failed: {}", ex.getMessage());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.UNAUTHORIZED.value())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .message("Authentication failed")
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Handle access denied exceptions
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ErrorResponse handleAccessDeniedException(
            AccessDeniedException ex,
            WebRequest request) {

        log.error("Access denied: {}", ex.getMessage());

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.FORBIDDEN.value())
                .error(HttpStatus.FORBIDDEN.getReasonPhrase())
                .message("You do not have permission to access this resource")
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Generic exception handler (fallback)
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse handleGenericException(
            Exception ex,
            WebRequest request) {

        log.error("Unexpected error occurred", ex);

        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message("An unexpected error occurred")
                .path(getRequestPath(request))
                .traceId(getTraceId())
                .build();
    }

    // Helper methods
    private String getRequestPath(WebRequest request) {
        return ((ServletWebRequest) request).getRequest().getRequestURI();
    }

    private String getTraceId() {
        // In a real application, this would come from MDC or tracing context
        return UUID.randomUUID().toString();
    }
}
```

## Using Business Exceptions in Services

### Example Service Implementation

```java
@Service
@Slf4j
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserDto getUserById(Long id) {
        log.debug("Fetching user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        return UserMapper.toDto(user);
    }

    public UserDto createUser(CreateUserRequest request) {
        log.debug("Creating user with username: {}", request.getUsername());

        // Business validation
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResourceAlreadyExistsException("User", request.getUsername());
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResourceAlreadyExistsException("User email", request.getEmail());
        }

        User user = UserMapper.toEntity(request);
        user = userRepository.save(user);

        log.info("User created successfully with ID: {}", user.getId());
        return UserMapper.toDto(user);
    }

    public UserDto updateUser(Long id, UpdateUserRequest request) {
        log.debug("Updating user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        // Business rule validation
        if (!user.getEmail().equals(request.getEmail()) &&
            userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessRuleViolationException(
                "Email already in use by another user"
            );
        }

        // Update fields
        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());

        user = userRepository.save(user);
        log.info("User updated successfully with ID: {}", id);

        return UserMapper.toDto(user);
    }

    public void deleteUser(Long id) {
        log.debug("Deleting user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        // Business rule validation
        if (user.hasActiveOrders()) {
            throw new InvalidOperationException(
                "Cannot delete user with active orders"
            );
        }

        userRepository.delete(user);
        log.info("User deleted successfully with ID: {}", id);
    }

    public void activateUser(Long id) {
        log.debug("Activating user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new InvalidOperationException(
                "User is already active"
            );
        }

        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        log.info("User activated successfully with ID: {}", id);
    }
}
```

## HTTP Status Code Guidelines

| Status Code | Usage | Example |
|-------------|-------|---------|
| 200 OK | Successful GET, PUT, PATCH | Retrieving/updating resource |
| 201 Created | Successful POST | Creating new resource |
| 204 No Content | Successful DELETE | Deleting resource |
| 400 Bad Request | Validation errors, malformed requests | Invalid input data |
| 401 Unauthorized | Authentication required | Missing/invalid token |
| 403 Forbidden | Authenticated but not authorized | Insufficient permissions |
| 404 Not Found | Resource doesn't exist | User ID not found |
| 409 Conflict | Resource already exists | Duplicate username |
| 422 Unprocessable Entity | Business rule violation | Cannot delete active user |
| 500 Internal Server Error | Unexpected server error | Database connection failed |

## Best Practices

### 1. Use Specific Exception Types
```java
// Good
throw new ResourceNotFoundException("User", userId);

// Bad
throw new RuntimeException("User not found");
```

### 2. Don't Expose Sensitive Information
```java
// Good
log.error("Database error occurred", ex);
return "A database error occurred";

// Bad - exposes internal details
return "SQL Error: " + ex.getMessage();
```

### 3. Log Appropriately
```java
// User errors - warn or debug
log.warn("User not found with ID: {}", id);

// System errors - error
log.error("Database connection failed", ex);

// Business validations - debug
log.debug("Validation failed for user creation");
```

### 4. Include Correlation IDs
```java
// Add trace ID for request tracking
errorResponse.setTraceId(MDC.get("traceId"));
```

### 5. Return Consistent Error Structures
Always use the same ErrorResponse structure across all endpoints.

### 6. Handle Async Exceptions
```java
@Configuration
public class AsyncExceptionHandler implements AsyncUncaughtExceptionHandler {

    @Override
    public void handleUncaughtException(Throwable ex, Method method, Object... params) {
        log.error("Async exception in method: {}", method.getName(), ex);
    }
}
```

## Testing Error Handling

```java
@WebMvcTest(UserController.class)
class UserControllerExceptionTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Test
    void getUserById_NotFound_ShouldReturn404() throws Exception {
        when(userService.getUserById(999L))
                .thenThrow(new ResourceNotFoundException("User", "999"));

        mockMvc.perform(get("/api/users/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/users/999"));
    }

    @Test
    void createUser_DuplicateUsername_ShouldReturn409() throws Exception {
        when(userService.createUser(any()))
                .thenThrow(new ResourceAlreadyExistsException("User", "john_doe"));

        String request = """
            {
                "username": "john_doe",
                "email": "john@example.com",
                "password": "SecurePass123!"
            }
            """;

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
```

## Error Handling Checklist

- [ ] Create `@RestControllerAdvice` class
- [ ] Define custom business exception hierarchy
- [ ] Handle validation exceptions (MethodArgumentNotValidException)
- [ ] Handle constraint violations (ConstraintViolationException)
- [ ] Handle resource not found scenarios
- [ ] Handle authentication/authorization errors
- [ ] Handle malformed request errors
- [ ] Include generic exception handler as fallback
- [ ] Return consistent ErrorResponse structure
- [ ] Include appropriate HTTP status codes
- [ ] Log errors appropriately (don't expose sensitive data)
- [ ] Include correlation/trace IDs
- [ ] Don't expose internal implementation details
- [ ] Test all exception scenarios
- [ ] Document error responses in API docs
