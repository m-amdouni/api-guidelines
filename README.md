# REST API Guidelines

> Comprehensive best practices and guidelines for building secure REST APIs with Spring Boot

## Overview

This repository provides comprehensive guidelines and a working example for implementing secure, well-structured REST APIs using Spring Boot. It covers essential topics including naming conventions, validation, error handling, security, and API documentation.

## Table of Contents

- [Quick Start](#quick-start)
- [Documentation](#documentation)
- [Example Project](#example-project)
- [Key Features](#key-features)
- [Guidelines](#guidelines)
- [Running the Example](#running-the-example)
- [Contributing](#contributing)

## Quick Start

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd api-guidelines
   ```

2. **Run the example project**
   ```bash
   cd example-project
   mvn spring-boot:run
   ```

3. **Access Swagger UI**
   - Open browser: http://localhost:8080/swagger-ui.html
   - Explore and test the API interactively

4. **Access H2 Console** (dev only)
   - Open browser: http://localhost:8080/h2-console
   - JDBC URL: `jdbc:h2:mem:testdb`
   - Username: `sa`
   - Password: (leave empty)

## Documentation

### Core Guidelines

1. **[Naming Conventions](docs/naming-conventions.md)**
   - REST API URL structure
   - Kebab-case for URLs
   - HTTP method usage (GET, POST, PUT, PATCH, DELETE)
   - Resource naming best practices
   - Query parameters and versioning

2. **[Validation Best Practices](docs/validation.md)**
   - Bean Validation with Jakarta
   - Request body validation
   - Path variable and query parameter validation
   - Custom validators
   - Validation groups
   - Error response formatting

3. **[Error Handling](docs/error-handling.md)**
   - Global exception handling with @ControllerAdvice
   - Custom business exceptions
   - Standardized error responses
   - HTTP status codes
   - Logging best practices

4. **[API Documentation](docs/api-documentation.md)**
   - OpenAPI 3.0 / Swagger integration
   - Documenting endpoints with annotations
   - Schema documentation
   - Example values
   - Testing documentation

5. **[Project Structure](docs/project-structure.md)**
   - Recommended package organization
   - Layer architecture (Controller, Service, Repository)
   - DTOs vs Entities
   - Dependency injection patterns
   - Testing structure

6. **[Security Best Practices](docs/security.md)**
   - JWT authentication
   - Password encoding
   - Input validation and sanitization
   - SQL injection prevention
   - XSS prevention
   - HTTPS and TLS
   - CORS configuration
   - Rate limiting
   - Security headers

## Example Project

The `example-project` directory contains a complete Spring Boot application demonstrating all the guidelines in practice.

### Project Structure

```
example-project/
├── src/main/java/com/example/apiguidelines/
│   ├── ApiGuidelinesApplication.java
│   ├── controller/          # REST controllers with OpenAPI docs
│   ├── service/             # Business logic layer
│   ├── repository/          # Data access layer
│   ├── model/
│   │   ├── entity/          # JPA entities
│   │   └── enums/           # Enumerations
│   ├── dto/
│   │   ├── request/         # Request DTOs with validation
│   │   └── response/        # Response DTOs
│   ├── mapper/              # Entity-DTO converters
│   ├── exception/           # Custom business exceptions
│   ├── config/              # Configuration classes
│   └── validation/          # Custom validators
└── src/main/resources/
    └── application.yml      # Application configuration
```

### Key Features Demonstrated

#### 1. RESTful API Design
- Proper use of HTTP methods (GET, POST, PUT, DELETE)
- Kebab-case URLs (`/api/users`, `/api/user-profiles`)
- Resource-based endpoints (nouns, not verbs)
- Nested resources where appropriate

#### 2. Comprehensive Validation
```java
@PostMapping
public ResponseEntity<UserDto> createUser(@Valid @RequestBody CreateUserRequest request) {
    // Validation happens automatically before method execution
}
```

#### 3. Global Error Handling
```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(...) {
        // Consistent error responses across the application
    }
}
```

#### 4. OpenAPI Documentation
```java
@Operation(summary = "Create a new user")
@ApiResponses({
    @ApiResponse(responseCode = "201", description = "User created"),
    @ApiResponse(responseCode = "400", description = "Invalid input")
})
```

#### 5. Security Configuration
- BCrypt password encoding
- CORS configuration
- Stateless session management
- Security headers

## Guidelines

### Naming Conventions

✅ **DO:**
```java
@GetMapping("/api/user-profiles")        // Kebab-case
@PostMapping("/api/product-categories")  // Plural nouns
```

❌ **DON'T:**
```java
@GetMapping("/api/getUserProfiles")      // Verbs in URLs
@GetMapping("/api/product_categories")   // Snake case
```

### Validation

✅ **DO:**
```java
@NotBlank(message = "Username is required")
@Size(min = 3, max = 50)
@Pattern(regexp = "^[a-zA-Z0-9_-]+$")
private String username;
```

❌ **DON'T:**
```java
private String username;  // No validation
```

### Error Handling

✅ **DO:**
```java
throw new ResourceNotFoundException("User", id.toString());
```

❌ **DON'T:**
```java
throw new RuntimeException("User not found");  // Generic exception
```

### Security

✅ **DO:**
```java
user.setPassword(passwordEncoder.encode(plainPassword));
```

❌ **DON'T:**
```java
user.setPassword(plainPassword);  // Never store plain text passwords!
```

## Running the Example

### Prerequisites
- Java 17 or higher
- Maven 3.6+

### Build and Run

```bash
cd example-project

# Build the project
mvn clean install

# Run the application
mvn spring-boot:run

# Or run the JAR
java -jar target/api-guidelines-1.0.0-SNAPSHOT.jar
```

### Test the API

Using cURL:
```bash
# Get all users
curl http://localhost:8080/api/users

# Create a user
curl -X POST http://localhost:8080/api/users \
  -H "Content-Type: application/json" \
  -d '{
    "username": "johndoe",
    "email": "john@example.com",
    "password": "SecurePass123!",
    "fullName": "John Doe",
    "age": 30
  }'

# Get user by ID
curl http://localhost:8080/api/users/1

# Update user
curl -X PUT http://localhost:8080/api/users/1 \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.updated@example.com",
    "fullName": "John Updated",
    "age": 31
  }'

# Delete user
curl -X DELETE http://localhost:8080/api/users/1
```

Using Swagger UI:
1. Navigate to http://localhost:8080/swagger-ui.html
2. Expand any endpoint
3. Click "Try it out"
4. Fill in parameters
5. Click "Execute"

## API Endpoints

### User Management

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/users` | Get all users |
| GET | `/api/users/{id}` | Get user by ID |
| POST | `/api/users` | Create new user |
| PUT | `/api/users/{id}` | Update user |
| DELETE | `/api/users/{id}` | Delete user |
| POST | `/api/users/{id}/activate` | Activate user |
| POST | `/api/users/{id}/suspend` | Suspend user |

## Best Practices Checklist

### API Design
- [ ] Use kebab-case for URLs
- [ ] Use proper HTTP methods
- [ ] Use nouns for resources (not verbs)
- [ ] Implement pagination for lists
- [ ] Version your API
- [ ] Return appropriate status codes

### Validation
- [ ] Validate all user input
- [ ] Use Bean Validation annotations
- [ ] Provide clear error messages
- [ ] Validate at controller layer
- [ ] Implement business validation in service layer

### Error Handling
- [ ] Use @RestControllerAdvice
- [ ] Create custom exception hierarchy
- [ ] Return standardized error responses
- [ ] Log errors appropriately
- [ ] Don't expose sensitive information

### Security
- [ ] Hash passwords with BCrypt
- [ ] Implement authentication (JWT/OAuth2)
- [ ] Configure CORS properly
- [ ] Validate and sanitize input
- [ ] Use HTTPS in production
- [ ] Implement rate limiting
- [ ] Add security headers

### Documentation
- [ ] Add OpenAPI/Swagger
- [ ] Document all endpoints
- [ ] Provide example values
- [ ] Document error responses
- [ ] Keep documentation up to date

### Code Organization
- [ ] Follow layer architecture
- [ ] Use DTOs for API contracts
- [ ] Keep controllers thin
- [ ] Business logic in service layer
- [ ] Use constructor injection
- [ ] Write unit and integration tests

## Technologies Used

- **Spring Boot 3.2.0** - Application framework
- **Spring Data JPA** - Data persistence
- **Spring Security** - Security framework
- **Spring Validation** - Input validation
- **SpringDoc OpenAPI** - API documentation
- **H2 Database** - In-memory database (dev)
- **Lombok** - Boilerplate code reduction
- **BCrypt** - Password hashing

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## License

This project is licensed under the Apache License 2.0 - see the LICENSE file for details.

## Support

For questions or issues:
- Open an issue in this repository
- Email: api-support@example.com

## Additional Resources

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [Spring Security Documentation](https://spring.io/projects/spring-security)
- [OpenAPI Specification](https://swagger.io/specification/)
- [REST API Best Practices](https://restfulapi.net/)
- [OWASP Top 10](https://owasp.org/www-project-top-ten/)

---

**Made with ❤️ for secure API development**
