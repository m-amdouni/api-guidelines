# Security Best Practices

## Overview
Security is paramount for REST APIs. This guide covers essential security practices including authentication, authorization, input validation, and common vulnerability prevention.

## Authentication and Authorization

### JWT-Based Authentication

#### Dependencies
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.3</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.3</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.3</version>
    <scope>runtime</scope>
</dependency>
```

#### JWT Token Provider

```java
@Component
public class JwtTokenProvider {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration}")
    private long jwtExpirationMs;

    public String generateToken(Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + jwtExpirationMs);

        return Jwts.builder()
                .setSubject(userDetails.getUsername())
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(SignatureAlgorithm.HS512, jwtSecret)
                .compact();
    }

    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(jwtSecret)
                .build()
                .parseClaimsJws(token)
                .getBody();

        return claims.getSubject();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                .setSigningKey(jwtSecret)
                .build()
                .parseClaimsJws(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.error("Invalid JWT token: {}", e.getMessage());
        }
        return false;
    }
}
```

#### JWT Authentication Filter

```java
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Autowired
    private UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        try {
            String jwt = getJwtFromRequest(request);

            if (jwt != null && tokenProvider.validateToken(jwt)) {
                String username = tokenProvider.getUsernameFromToken(jwt);
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                    );

                authentication.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
                );

                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            logger.error("Could not set user authentication in security context", ex);
        }

        filterChain.doFilter(request, response);
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
```

### Security Configuration

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Autowired
    private JwtAuthenticationEntryPoint authenticationEntryPoint;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exception ->
                exception.authenticationEntryPoint(authenticationEntryPoint))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            );

        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList("https://example.com"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
```

### Method-Level Security

```java
@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<List<UserDto>> getAllUsers() {
        // Implementation
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        // Implementation
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")
    public ResponseEntity<UserDto> updateUser(
            @PathVariable Long id,
            @RequestBody UpdateUserRequest request) {
        // Users can update their own profile, admins can update anyone
    }
}
```

## Password Security

### Password Encoding

```java
@Service
public class UserService {

    private final PasswordEncoder passwordEncoder;

    public UserDto createUser(CreateUserRequest request) {
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());

        // Always hash passwords
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        user = userRepository.save(user);
        return userMapper.toDto(user);
    }

    public boolean verifyPassword(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }
}
```

### Password Requirements

```java
@Pattern(
    regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=])(?=\\S+$).{8,}$",
    message = "Password must contain at least 8 characters, one uppercase, one lowercase, one digit, and one special character"
)
private String password;
```

## Input Validation and Sanitization

### Prevent SQL Injection

Always use parameterized queries:

```java
// Good - Using JPA/Spring Data (automatically prevents SQL injection)
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    @Query("SELECT u FROM User u WHERE u.email = :email")
    Optional<User> findByEmail(@Param("email") String email);
}

// Bad - String concatenation (vulnerable to SQL injection)
@Query(value = "SELECT * FROM users WHERE username = '" + username + "'", nativeQuery = true)
User findByUsernameBad(String username);
```

### Prevent XSS (Cross-Site Scripting)

```java
import org.apache.commons.text.StringEscapeUtils;

@Service
public class SanitizationService {

    public String sanitizeHtml(String input) {
        return StringEscapeUtils.escapeHtml4(input);
    }

    public String sanitizeForJson(String input) {
        return StringEscapeUtils.escapeJson(input);
    }
}
```

### Input Validation

```java
public class CreateUserRequest {

    @NotBlank
    @Size(min = 3, max = 50)
    @Pattern(
        regexp = "^[a-zA-Z0-9_-]+$",
        message = "Username can only contain alphanumeric characters, underscore, and hyphen"
    )
    private String username;

    @NotBlank
    @Email
    private String email;

    // Prevent command injection in file paths
    @Pattern(
        regexp = "^[a-zA-Z0-9._-]+$",
        message = "Filename contains invalid characters"
    )
    private String filename;
}
```

## HTTPS and TLS

### Force HTTPS in Production

```yaml
# application-prod.yml
server:
  port: 443
  ssl:
    enabled: true
    key-store: classpath:keystore.p12
    key-store-password: ${KEYSTORE_PASSWORD}
    key-store-type: PKCS12
    key-alias: tomcat
```

### Redirect HTTP to HTTPS

```java
@Configuration
public class HttpsRedirectConfig {

    @Bean
    public ServletWebServerFactory servletContainer() {
        TomcatServletWebServerFactory tomcat = new TomcatServletWebServerFactory() {
            @Override
            protected void postProcessContext(Context context) {
                SecurityConstraint securityConstraint = new SecurityConstraint();
                securityConstraint.setUserConstraint("CONFIDENTIAL");
                SecurityCollection collection = new SecurityCollection();
                collection.addPattern("/*");
                securityConstraint.addCollection(collection);
                context.addConstraint(securityConstraint);
            }
        };
        tomcat.addAdditionalTomcatConnectors(redirectConnector());
        return tomcat;
    }

    private Connector redirectConnector() {
        Connector connector = new Connector("org.apache.coyote.http11.Http11NioProtocol");
        connector.setScheme("http");
        connector.setPort(80);
        connector.setSecure(false);
        connector.setRedirectPort(443);
        return connector;
    }
}
```

## Rate Limiting

### Using Bucket4j

```java
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private final Map<String, Bucket> cache = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String clientIp = getClientIp(request);
        Bucket bucket = resolveBucket(clientIp);

        if (bucket.tryConsume(1)) {
            filterChain.doFilter(request, response);
        } else {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.getWriter().write("Too many requests");
        }
    }

    private Bucket resolveBucket(String clientIp) {
        return cache.computeIfAbsent(clientIp, k -> createNewBucket());
    }

    private Bucket createNewBucket() {
        Bandwidth limit = Bandwidth.classic(100, Refill.intervally(100, Duration.ofMinutes(1)));
        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
```

## CORS Configuration

```java
@Configuration
public class CorsConfig {

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Only allow specific origins (don't use "*" in production)
        configuration.setAllowedOrigins(Arrays.asList(
            "https://example.com",
            "https://app.example.com"
        ));

        // Specify allowed methods
        configuration.setAllowedMethods(Arrays.asList(
            "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
        ));

        // Specify allowed headers
        configuration.setAllowedHeaders(Arrays.asList(
            "Authorization",
            "Content-Type",
            "X-Requested-With"
        ));

        // Allow credentials
        configuration.setAllowCredentials(true);

        // Cache preflight response for 1 hour
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
```

## Sensitive Data Protection

### Don't Log Sensitive Information

```java
@Service
@Slf4j
public class UserService {

    public UserDto createUser(CreateUserRequest request) {
        // Bad - logs password
        log.debug("Creating user: {}", request);

        // Good - exclude sensitive data
        log.debug("Creating user with username: {}", request.getUsername());

        // Implementation
    }
}
```

### Mask Sensitive Data in Responses

```java
@Data
public class UserDto {

    private Long id;
    private String username;

    @JsonIgnore  // Never include password in responses
    private String password;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String socialSecurityNumber;

    // Email masking
    public String getMaskedEmail() {
        String[] parts = email.split("@");
        return parts[0].charAt(0) + "***@" + parts[1];
    }
}
```

### Environment Variables for Secrets

```yaml
# application.yml - Never hardcode secrets
spring:
  datasource:
    url: ${DATABASE_URL}
    username: ${DATABASE_USERNAME}
    password: ${DATABASE_PASSWORD}

jwt:
  secret: ${JWT_SECRET}
  expiration: ${JWT_EXPIRATION:86400000}
```

## Security Headers

```java
@Configuration
public class SecurityHeadersConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.headers(headers -> headers
            .contentSecurityPolicy(csp ->
                csp.policyDirectives("default-src 'self'"))
            .xssProtection(xss -> xss.headerValue(XXssProtectionHeaderWriter.HeaderValue.ENABLED_MODE_BLOCK))
            .contentTypeOptions(Customizer.withDefaults())
            .frameOptions(frame -> frame.deny())
            .httpStrictTransportSecurity(hsts -> hsts
                .includeSubDomains(true)
                .maxAgeInSeconds(31536000))
        );

        return http.build();
    }
}
```

## API Key Security (Alternative Auth)

```java
@Component
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    @Value("${api.key.header:X-API-Key}")
    private String apiKeyHeader;

    @Autowired
    private ApiKeyService apiKeyService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String apiKey = request.getHeader(apiKeyHeader);

        if (apiKey != null && apiKeyService.isValid(apiKey)) {
            // Set authentication in context
            ApiKeyAuthentication authentication = new ApiKeyAuthentication(apiKey);
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}
```

## Audit Logging

```java
@Aspect
@Component
@Slf4j
public class AuditAspect {

    @Around("@annotation(audited)")
    public Object auditMethod(ProceedingJoinPoint joinPoint, Audited audited) throws Throwable {
        String username = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        log.info("AUDIT: User '{}' invoked method '{}' with args: {}",
                 username, methodName, Arrays.toString(args));

        try {
            Object result = joinPoint.proceed();
            log.info("AUDIT: Method '{}' completed successfully", methodName);
            return result;
        } catch (Exception e) {
            log.error("AUDIT: Method '{}' failed with exception", methodName, e);
            throw e;
        }
    }
}

// Usage
@Service
public class UserService {

    @Audited
    public void deleteUser(Long id) {
        // Implementation
    }
}
```

## Security Best Practices Checklist

### Authentication & Authorization
- [ ] Implement JWT or OAuth2 for authentication
- [ ] Use HTTPS/TLS in production
- [ ] Hash passwords with BCrypt (strength 12+)
- [ ] Implement proper session management
- [ ] Use method-level security annotations
- [ ] Implement role-based access control (RBAC)
- [ ] Validate tokens on every request
- [ ] Implement token refresh mechanism

### Input Validation
- [ ] Validate all user input
- [ ] Use Bean Validation annotations
- [ ] Sanitize input to prevent XSS
- [ ] Use parameterized queries (prevent SQL injection)
- [ ] Validate file uploads (type, size, content)
- [ ] Limit request size
- [ ] Validate content types

### Data Protection
- [ ] Never log sensitive data (passwords, tokens, SSNs)
- [ ] Use @JsonIgnore for sensitive fields
- [ ] Store secrets in environment variables
- [ ] Encrypt sensitive data at rest
- [ ] Use HTTPS for data in transit
- [ ] Implement data masking for PII
- [ ] Secure database credentials

### API Security
- [ ] Implement rate limiting
- [ ] Configure CORS properly (no "*" in production)
- [ ] Add security headers (CSP, HSTS, X-Frame-Options)
- [ ] Disable unnecessary HTTP methods
- [ ] Implement request/response logging
- [ ] Add API versioning
- [ ] Document security requirements

### Error Handling
- [ ] Don't expose stack traces to clients
- [ ] Use generic error messages for security issues
- [ ] Log security events
- [ ] Implement proper exception handling
- [ ] Return appropriate HTTP status codes

### Dependencies & Configuration
- [ ] Keep dependencies up to date
- [ ] Use dependency vulnerability scanning
- [ ] Disable debug mode in production
- [ ] Remove default credentials
- [ ] Minimize exposed endpoints
- [ ] Configure security headers
- [ ] Implement audit logging

### Testing
- [ ] Test authentication flows
- [ ] Test authorization rules
- [ ] Test input validation
- [ ] Perform security scanning (SAST/DAST)
- [ ] Test rate limiting
- [ ] Test CORS configuration
- [ ] Penetration testing

## Common Vulnerabilities to Avoid

1. **SQL Injection** - Use parameterized queries
2. **XSS** - Sanitize all user input
3. **CSRF** - Use CSRF tokens (or stateless JWT)
4. **Broken Authentication** - Proper password policies, MFA
5. **Sensitive Data Exposure** - Encrypt data, use HTTPS
6. **XML External Entities (XXE)** - Disable XML external entity processing
7. **Broken Access Control** - Implement proper authorization
8. **Security Misconfiguration** - Harden configurations
9. **Using Components with Known Vulnerabilities** - Keep dependencies updated
10. **Insufficient Logging & Monitoring** - Implement comprehensive logging
