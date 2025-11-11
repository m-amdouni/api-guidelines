# Project Structure Best Practices

## Overview
A well-organized project structure improves maintainability, scalability, and team collaboration. This guide covers recommended package organization for Spring Boot REST APIs.

## Recommended Project Structure

```
src/
├── main/
│   ├── java/
│   │   └── com/
│   │       └── example/
│   │           └── apiguidelines/
│   │               ├── ApiGuidelinesApplication.java
│   │               ├── controller/
│   │               │   ├── UserController.java
│   │               │   ├── ProductController.java
│   │               │   └── OrderController.java
│   │               ├── service/
│   │               │   ├── UserService.java
│   │               │   ├── ProductService.java
│   │               │   └── OrderService.java
│   │               ├── repository/
│   │               │   ├── UserRepository.java
│   │               │   ├── ProductRepository.java
│   │               │   └── OrderRepository.java
│   │               ├── model/
│   │               │   ├── entity/
│   │               │   │   ├── User.java
│   │               │   │   ├── Product.java
│   │               │   │   └── Order.java
│   │               │   └── enums/
│   │               │       ├── UserStatus.java
│   │               │       └── OrderStatus.java
│   │               ├── dto/
│   │               │   ├── request/
│   │               │   │   ├── CreateUserRequest.java
│   │               │   │   └── UpdateUserRequest.java
│   │               │   └── response/
│   │               │       ├── UserDto.java
│   │               │       └── ErrorResponse.java
│   │               ├── mapper/
│   │               │   ├── UserMapper.java
│   │               │   └── ProductMapper.java
│   │               ├── exception/
│   │               │   ├── BusinessException.java
│   │               │   ├── ResourceNotFoundException.java
│   │               │   └── ResourceAlreadyExistsException.java
│   │               ├── config/
│   │               │   ├── OpenApiConfig.java
│   │               │   ├── SecurityConfig.java
│   │               │   └── GlobalExceptionHandler.java
│   │               ├── security/
│   │               │   ├── JwtTokenProvider.java
│   │               │   └── JwtAuthenticationFilter.java
│   │               ├── validation/
│   │               │   ├── PhoneNumberValidator.java
│   │               │   └── ValidPhoneNumber.java
│   │               └── util/
│   │                   ├── DateUtils.java
│   │                   └── StringUtils.java
│   └── resources/
│       ├── application.yml
│       ├── application-dev.yml
│       ├── application-prod.yml
│       ├── db/
│       │   └── migration/
│       │       ├── V1__create_users_table.sql
│       │       └── V2__create_products_table.sql
│       ├── static/
│       └── templates/
└── test/
    └── java/
        └── com/
            └── example/
                └── apiguidelines/
                    ├── controller/
                    │   └── UserControllerTest.java
                    ├── service/
                    │   └── UserServiceTest.java
                    ├── repository/
                    │   └── UserRepositoryTest.java
                    └── integration/
                        └── UserIntegrationTest.java
```

## Package Descriptions

### 1. Controller Layer (`controller/`)
REST API endpoints and request handling.

**Responsibilities:**
- Handle HTTP requests/responses
- Validate request parameters (with help from validation framework)
- Call service layer methods
- Return appropriate HTTP status codes
- Document API with OpenAPI annotations

**Example:**
```java
@RestController
@RequestMapping("/api/users")
@Tag(name = "User Management")
@Validated
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        UserDto user = userService.getUserById(id);
        return ResponseEntity.ok(user);
    }

    @PostMapping
    public ResponseEntity<UserDto> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserDto user = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }
}
```

### 2. Service Layer (`service/`)
Business logic and orchestration.

**Responsibilities:**
- Implement business rules
- Transaction management
- Coordinate between multiple repositories
- Perform business validations
- Handle business exceptions

**Example:**
```java
@Service
@Transactional
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    public UserDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));
        return userMapper.toDto(user);
    }

    public UserDto createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResourceAlreadyExistsException("User", request.getUsername());
        }

        User user = userMapper.toEntity(request);
        user = userRepository.save(user);
        return userMapper.toDto(user);
    }
}
```

### 3. Repository Layer (`repository/`)
Data access and persistence.

**Responsibilities:**
- Database operations (CRUD)
- Custom queries
- Extend Spring Data JPA repositories

**Example:**
```java
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    @Query("SELECT u FROM User u WHERE u.status = :status")
    List<User> findByStatus(@Param("status") UserStatus status);

    @Query("SELECT u FROM User u WHERE u.createdAt >= :date")
    List<User> findUsersCreatedAfter(@Param("date") LocalDateTime date);
}
```

### 4. Model Layer (`model/`)

#### Entities (`model/entity/`)
JPA entities representing database tables.

**Example:**
```java
@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "full_name")
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
```

#### Enums (`model/enums/`)
**Example:**
```java
public enum UserStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED,
    PENDING_VERIFICATION
}
```

### 5. DTO Layer (`dto/`)

#### Request DTOs (`dto/request/`)
Input data from clients.

**Example:**
```java
@Data
public class CreateUserRequest {

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50)
    private String username;

    @NotBlank(message = "Email is required")
    @Email
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 100)
    private String password;

    private String fullName;
}
```

#### Response DTOs (`dto/response/`)
Output data to clients.

**Example:**
```java
@Data
@Builder
public class UserDto {

    private Long id;
    private String username;
    private String email;
    private String fullName;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

### 6. Mapper Layer (`mapper/`)
Convert between entities and DTOs.

**Example:**
```java
@Component
public class UserMapper {

    public UserDto toDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .status(user.getStatus().name())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    public User toEntity(CreateUserRequest request) {
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword()); // Should be encoded in service
        user.setFullName(request.getFullName());
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }

    public void updateEntityFromDto(User user, UpdateUserRequest request) {
        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
    }
}
```

### 7. Exception Layer (`exception/`)
Custom exception classes.

**Example:**
```java
public abstract class BusinessException extends RuntimeException {
    private final String errorCode;
    private final HttpStatus httpStatus;

    // Constructor and getters
}

public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String resourceName, String identifier) {
        super(
            String.format("%s not found with identifier: %s", resourceName, identifier),
            "RESOURCE_NOT_FOUND",
            HttpStatus.NOT_FOUND
        );
    }
}
```

### 8. Config Layer (`config/`)
Application configuration classes.

**Includes:**
- `OpenApiConfig.java` - Swagger/OpenAPI configuration
- `SecurityConfig.java` - Spring Security configuration
- `GlobalExceptionHandler.java` - @RestControllerAdvice for exception handling
- `CorsConfig.java` - CORS configuration
- `WebConfig.java` - Web MVC configuration

### 9. Security Layer (`security/`)
Security-related components.

**Includes:**
- JWT token providers
- Authentication filters
- Security utilities
- Custom authentication providers

### 10. Validation Layer (`validation/`)
Custom validators.

**Example:**
```java
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PhoneNumberValidator.class)
public @interface ValidPhoneNumber {
    String message() default "Invalid phone number";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

public class PhoneNumberValidator implements ConstraintValidator<ValidPhoneNumber, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Validation logic
    }
}
```

### 11. Util Layer (`util/`)
Utility and helper classes.

**Example:**
```java
public class DateUtils {
    public static LocalDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay();
    }

    public static LocalDateTime endOfDay(LocalDate date) {
        return date.atTime(LocalTime.MAX);
    }
}
```

## Layer Communication Rules

### Best Practices

1. **Controller → Service → Repository**
   - Controllers should ONLY call services
   - Services can call repositories and other services
   - Repositories should ONLY handle data access

2. **Never Skip Layers**
   ```java
   // Bad - Controller calling repository directly
   @RestController
   public class UserController {
       @Autowired
       private UserRepository userRepository;
   }

   // Good - Controller calling service
   @RestController
   public class UserController {
       private final UserService userService;
   }
   ```

3. **Use DTOs for API Contracts**
   ```java
   // Bad - Exposing entities to clients
   @GetMapping("/{id}")
   public ResponseEntity<User> getUser(@PathVariable Long id) {
       return ResponseEntity.ok(userRepository.findById(id).get());
   }

   // Good - Using DTOs
   @GetMapping("/{id}")
   public ResponseEntity<UserDto> getUser(@PathVariable Long id) {
       return ResponseEntity.ok(userService.getUserById(id));
   }
   ```

4. **Keep Business Logic in Service Layer**
   ```java
   // Bad - Business logic in controller
   @PostMapping
   public ResponseEntity<UserDto> createUser(@RequestBody CreateUserRequest request) {
       if (userRepository.existsByUsername(request.getUsername())) {
           throw new BusinessException("Username exists");
       }
       User user = userMapper.toEntity(request);
       user = userRepository.save(user);
       return ResponseEntity.ok(userMapper.toDto(user));
   }

   // Good - Business logic in service
   @PostMapping
   public ResponseEntity<UserDto> createUser(@RequestBody CreateUserRequest request) {
       UserDto user = userService.createUser(request);
       return ResponseEntity.status(HttpStatus.CREATED).body(user);
   }
   ```

## Package by Feature (Alternative)

For larger applications, consider organizing by feature:

```
src/main/java/com/example/apiguidelines/
├── user/
│   ├── UserController.java
│   ├── UserService.java
│   ├── UserRepository.java
│   ├── User.java
│   ├── UserDto.java
│   └── UserMapper.java
├── product/
│   ├── ProductController.java
│   ├── ProductService.java
│   ├── ProductRepository.java
│   ├── Product.java
│   ├── ProductDto.java
│   └── ProductMapper.java
└── common/
    ├── exception/
    ├── config/
    └── util/
```

## Configuration Files

### Application Properties

#### application.yml (Main)
```yaml
spring:
  application:
    name: api-guidelines
  profiles:
    active: ${ACTIVE_PROFILE:dev}
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
    properties:
      hibernate:
        format_sql: true
  flyway:
    enabled: true
    baseline-on-migrate: true

server:
  port: 8080
  error:
    include-message: always
    include-binding-errors: always
    include-stacktrace: never

logging:
  level:
    root: INFO
    com.example.apiguidelines: DEBUG
```

#### application-dev.yml
```yaml
spring:
  datasource:
    url: jdbc:h2:mem:testdb
    username: sa
    password:
  h2:
    console:
      enabled: true

logging:
  level:
    org.hibernate.SQL: DEBUG
```

#### application-prod.yml
```yaml
spring:
  datasource:
    url: ${DATABASE_URL}
    username: ${DATABASE_USERNAME}
    password: ${DATABASE_PASSWORD}
  jpa:
    show-sql: false

logging:
  level:
    com.example.apiguidelines: INFO
```

## Dependency Injection Best Practices

### Constructor Injection (Recommended)
```java
@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    // Constructor injection - recommended
    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }
}
```

### Avoid Field Injection
```java
// Bad - Field injection
@Service
public class UserService {
    @Autowired
    private UserRepository userRepository;
}

// Good - Constructor injection
@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
}
```

## Testing Structure

### Test Packages Mirror Main Packages
```
src/test/java/com/example/apiguidelines/
├── controller/
│   └── UserControllerTest.java
├── service/
│   └── UserServiceTest.java
├── repository/
│   └── UserRepositoryTest.java
└── integration/
    └── UserIntegrationTest.java
```

### Test Categories

**Unit Tests:**
```java
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    // Tests
}
```

**Integration Tests:**
```java
@SpringBootTest
@AutoConfigureMockMvc
class UserIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    // Tests
}
```

**Repository Tests:**
```java
@DataJpaTest
class UserRepositoryTest {
    @Autowired
    private UserRepository userRepository;

    // Tests
}
```

## Best Practices Checklist

- [ ] Organize code by layer (controller, service, repository)
- [ ] Keep entities separate from DTOs
- [ ] Use mappers to convert between entities and DTOs
- [ ] Never expose entities directly in API responses
- [ ] Follow consistent naming conventions
- [ ] Use constructor injection for dependencies
- [ ] Keep business logic in service layer
- [ ] Keep controllers thin (only request/response handling)
- [ ] Separate request and response DTOs
- [ ] Organize custom exceptions in exception package
- [ ] Keep configuration classes in config package
- [ ] Create utility classes for reusable code
- [ ] Mirror test package structure with main code
- [ ] Use appropriate Spring Boot starters
- [ ] Organize resources (application.yml, SQL scripts)
