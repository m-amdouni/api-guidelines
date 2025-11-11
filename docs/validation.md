# Parameter Validation Best Practices

## Overview
Input validation is critical for API security and data integrity. This guide covers validation strategies using Spring Boot and Jakarta Bean Validation (formerly Java EE Bean Validation).

## Bean Validation Basics

### Dependencies

Add to `pom.xml`:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

### Common Validation Annotations

| Annotation | Description | Example |
|------------|-------------|---------|
| `@NotNull` | Field cannot be null | `@NotNull String name` |
| `@NotEmpty` | String/Collection cannot be null or empty | `@NotEmpty String email` |
| `@NotBlank` | String cannot be null, empty, or whitespace only | `@NotBlank String username` |
| `@Size` | String/Collection size constraints | `@Size(min=2, max=50)` |
| `@Min` / `@Max` | Numeric min/max values | `@Min(0) @Max(150)` |
| `@Email` | Valid email format | `@Email String email` |
| `@Pattern` | Regex pattern match | `@Pattern(regexp="^[0-9]+$")` |
| `@Past` / `@Future` | Date in past/future | `@Past LocalDate birthDate` |
| `@Positive` / `@Negative` | Number must be positive/negative | `@Positive BigDecimal price` |

## Request Validation

### Request Body Validation

Use `@Valid` or `@Validated` on request body parameters:

```java
@RestController
@RequestMapping("/api/users")
public class UserController {

    @PostMapping
    public ResponseEntity<UserDto> createUser(
            @Valid @RequestBody CreateUserRequest request) {
        // If validation fails, Spring automatically returns 400 Bad Request
        UserDto user = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }
}
```

### DTO with Validation Annotations

```java
public class CreateUserRequest {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$",
             message = "Username can only contain letters, numbers, underscore and hyphen")
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
    @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=]).*$",
             message = "Password must contain at least one digit, one lowercase, one uppercase, and one special character")
    private String password;

    @NotNull(message = "Age is required")
    @Min(value = 18, message = "Age must be at least 18")
    @Max(value = 150, message = "Age must be less than 150")
    private Integer age;

    @NotEmpty(message = "At least one phone number is required")
    @Size(max = 3, message = "Maximum 3 phone numbers allowed")
    private List<@Pattern(regexp = "^\\+?[1-9]\\d{1,14}$",
                          message = "Invalid phone number format") String> phoneNumbers;

    // Getters and setters
}
```

### Path Variable Validation

Use `@Validated` on the controller class and add constraints to path variables:

```java
@RestController
@RequestMapping("/api/users")
@Validated  // Required for path variable and request param validation
public class UserController {

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(
            @PathVariable
            @Min(value = 1, message = "User ID must be positive")
            Long id) {
        UserDto user = userService.getUserById(id);
        return ResponseEntity.ok(user);
    }
}
```

### Request Parameter Validation

```java
@RestController
@RequestMapping("/api/users")
@Validated
public class UserController {

    @GetMapping
    public ResponseEntity<Page<UserDto>> getUsers(
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Page must be non-negative")
            Integer page,

            @RequestParam(defaultValue = "20")
            @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 100, message = "Size must not exceed 100")
            Integer size,

            @RequestParam(required = false)
            @Pattern(regexp = "^(username|email|createdAt),(asc|desc)$",
                     message = "Sort format must be: field,direction")
            String sort) {

        Page<UserDto> users = userService.getUsers(page, size, sort);
        return ResponseEntity.ok(users);
    }
}
```

## Custom Validators

### Creating Custom Validation Annotation

```java
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PhoneNumberValidator.class)
@Documented
public @interface ValidPhoneNumber {
    String message() default "Invalid phone number";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
```

### Implementing the Validator

```java
public class PhoneNumberValidator implements ConstraintValidator<ValidPhoneNumber, String> {

    private static final Pattern PHONE_PATTERN =
        Pattern.compile("^\\+?[1-9]\\d{1,14}$");

    @Override
    public boolean isValid(String phoneNumber, ConstraintValidatorContext context) {
        if (phoneNumber == null) {
            return true; // Use @NotNull for null checks
        }
        return PHONE_PATTERN.matcher(phoneNumber).matches();
    }
}
```

### Using Custom Validator

```java
public class UpdateUserRequest {

    @ValidPhoneNumber(message = "Phone number format is invalid")
    private String phoneNumber;

    // Other fields
}
```

## Complex Validation Scenarios

### Class-Level Validation

For validations that involve multiple fields:

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordMatchesValidator.class)
public @interface PasswordMatches {
    String message() default "Passwords do not match";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
```

```java
public class PasswordMatchesValidator
        implements ConstraintValidator<PasswordMatches, PasswordChangeRequest> {

    @Override
    public boolean isValid(PasswordChangeRequest request,
                          ConstraintValidatorContext context) {
        if (request.getPassword() == null || request.getConfirmPassword() == null) {
            return true;
        }
        return request.getPassword().equals(request.getConfirmPassword());
    }
}
```

```java
@PasswordMatches
public class PasswordChangeRequest {

    @NotBlank
    private String password;

    @NotBlank
    private String confirmPassword;

    // Getters and setters
}
```

### Validation Groups

Use validation groups for different validation scenarios:

```java
public interface CreateValidation {}
public interface UpdateValidation {}

public class UserRequest {

    @Null(groups = CreateValidation.class,
          message = "ID must be null for creation")
    @NotNull(groups = UpdateValidation.class,
             message = "ID is required for update")
    private Long id;

    @NotBlank(groups = {CreateValidation.class, UpdateValidation.class})
    private String username;

    // Other fields
}
```

```java
@PostMapping
public ResponseEntity<UserDto> createUser(
        @Validated(CreateValidation.class)
        @RequestBody UserRequest request) {
    // Implementation
}

@PutMapping("/{id}")
public ResponseEntity<UserDto> updateUser(
        @PathVariable Long id,
        @Validated(UpdateValidation.class)
        @RequestBody UserRequest request) {
    // Implementation
}
```

## Business Logic Validation

Not all validation belongs in annotations. Complex business rules should be in the service layer:

```java
@Service
public class UserService {

    public UserDto createUser(CreateUserRequest request) {
        // Validate business rules
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException("Username already exists");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("Email already registered");
        }

        // Create user
        User user = userMapper.toEntity(request);
        user = userRepository.save(user);
        return userMapper.toDto(user);
    }
}
```

## Validation Error Responses

Proper error responses are handled by ControllerAdvice (see [Error Handling Guide](error-handling.md)):

```json
{
    "timestamp": "2025-11-11T10:30:00",
    "status": 400,
    "error": "Bad Request",
    "message": "Validation failed",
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
    "path": "/api/users"
}
```

## Best Practices

### 1. Validate Early
Validate at the controller level before processing:
```java
@PostMapping
public ResponseEntity<UserDto> createUser(@Valid @RequestBody CreateUserRequest request) {
    // Validation happens automatically before this code runs
}
```

### 2. Provide Clear Error Messages
```java
@NotBlank(message = "Username is required")  // Good
@NotBlank  // Bad - uses default message
```

### 3. Use Appropriate Annotations
```java
// For strings that must have content
@NotBlank String username;  // Good - rejects null, "", "   "

// For collections
@NotEmpty List<String> items;  // Good - rejects null and empty list

// For objects
@NotNull Object data;  // Good - only rejects null
```

### 4. Validate Nested Objects
```java
public class CreateOrderRequest {

    @Valid  // Don't forget @Valid on nested objects
    @NotNull
    private AddressDto shippingAddress;

    @Valid
    @NotEmpty
    private List<OrderItemDto> items;
}
```

### 5. Sanitize Input
Always sanitize user input to prevent injection attacks:
```java
public String sanitizeInput(String input) {
    return StringEscapeUtils.escapeHtml4(input);
}
```

### 6. Use DTOs for Validation
Never validate entities directly. Use separate DTOs:
```java
// Good - separate request DTO
public class CreateUserRequest { /* validation annotations */ }

// Bad - validating entity
@Entity
public class User { /* validation annotations */ }
```

## Validation Checklist

- [ ] Add `spring-boot-starter-validation` dependency
- [ ] Use `@Valid` for request body validation
- [ ] Use `@Validated` on controller class for path/param validation
- [ ] Provide clear, user-friendly error messages
- [ ] Validate nested objects with `@Valid`
- [ ] Use appropriate validation annotations for data types
- [ ] Implement custom validators for complex rules
- [ ] Perform business logic validation in service layer
- [ ] Return standardized error responses
- [ ] Sanitize all user input
- [ ] Use DTOs instead of entities for validation
- [ ] Test validation with both valid and invalid input

## Testing Validation

```java
@WebMvcTest(UserController.class)
class UserControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createUser_WithInvalidData_ShouldReturn400() throws Exception {
        String invalidRequest = """
            {
                "username": "ab",
                "email": "invalid-email",
                "age": 10
            }
            """;

        mockMvc.perform(post("/api/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors.length()").value(3));
    }
}
```
