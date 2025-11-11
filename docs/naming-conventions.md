# REST API Naming Conventions

## Overview
Consistent naming conventions make APIs intuitive and easy to use. This guide covers best practices for REST API endpoints.

## URL Structure

### Use Kebab-Case for URLs
URLs should use lowercase letters with hyphens (kebab-case) to separate words.

**Good:**
```
GET /api/user-profiles
GET /api/product-categories
POST /api/order-items
```

**Bad:**
```
GET /api/userProfiles      # camelCase
GET /api/product_categories # snake_case
GET /api/ProductCategories  # PascalCase
```

### Resource Naming

#### Use Nouns, Not Verbs
URLs should represent resources (nouns), not actions (verbs). The HTTP method indicates the action.

**Good:**
```
GET    /api/users           # Get all users
POST   /api/users           # Create a user
GET    /api/users/{id}      # Get a specific user
PUT    /api/users/{id}      # Update a user
DELETE /api/users/{id}      # Delete a user
```

**Bad:**
```
GET  /api/getUsers
POST /api/createUser
POST /api/deleteUser/{id}
```

#### Use Plural Nouns for Collections
Collection endpoints should use plural nouns.

**Good:**
```
GET /api/products
GET /api/orders
```

**Bad:**
```
GET /api/product
GET /api/order
```

## HTTP Methods (Verbs)

### Standard CRUD Operations

| HTTP Method | Operation | Example | Description |
|-------------|-----------|---------|-------------|
| `GET` | Read | `GET /api/users` | Retrieve resources |
| `POST` | Create | `POST /api/users` | Create a new resource |
| `PUT` | Update (Full) | `PUT /api/users/{id}` | Replace entire resource |
| `PATCH` | Update (Partial) | `PATCH /api/users/{id}` | Update specific fields |
| `DELETE` | Delete | `DELETE /api/users/{id}` | Remove a resource |

### Method Characteristics

#### GET
- **Idempotent**: Multiple identical requests have the same effect
- **Safe**: Does not modify resources
- **Cacheable**: Responses can be cached
- **Use for**: Retrieving data

```java
@GetMapping("/api/users")
public ResponseEntity<List<UserDto>> getAllUsers() {
    // Implementation
}

@GetMapping("/api/users/{id}")
public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
    // Implementation
}
```

#### POST
- **Non-idempotent**: Multiple requests create multiple resources
- **Not safe**: Modifies server state
- **Use for**: Creating new resources

```java
@PostMapping("/api/users")
public ResponseEntity<UserDto> createUser(@Valid @RequestBody CreateUserRequest request) {
    // Implementation
    return ResponseEntity.status(HttpStatus.CREATED).body(user);
}
```

#### PUT
- **Idempotent**: Multiple identical requests have the same effect
- **Not safe**: Modifies resources
- **Use for**: Complete resource replacement

```java
@PutMapping("/api/users/{id}")
public ResponseEntity<UserDto> updateUser(
    @PathVariable Long id,
    @Valid @RequestBody UpdateUserRequest request) {
    // Implementation
}
```

#### PATCH
- **Idempotent**: Multiple identical requests have the same effect
- **Not safe**: Modifies resources
- **Use for**: Partial resource updates

```java
@PatchMapping("/api/users/{id}")
public ResponseEntity<UserDto> partialUpdateUser(
    @PathVariable Long id,
    @Valid @RequestBody PatchUserRequest request) {
    // Implementation
}
```

#### DELETE
- **Idempotent**: Deleting same resource multiple times has same effect
- **Not safe**: Modifies resources
- **Use for**: Removing resources

```java
@DeleteMapping("/api/users/{id}")
public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
    // Implementation
    return ResponseEntity.noContent().build();
}
```

## Nested Resources

For resources that have a parent-child relationship:

**Good:**
```
GET    /api/users/{userId}/orders           # Get all orders for a user
POST   /api/users/{userId}/orders           # Create order for a user
GET    /api/users/{userId}/orders/{orderId} # Get specific order for a user
DELETE /api/users/{userId}/orders/{orderId} # Delete user's order
```

**Limit nesting depth** to 2-3 levels maximum to avoid complex URLs.

## Query Parameters

Use query parameters for filtering, sorting, pagination, and searching.

### Filtering
```
GET /api/products?category=electronics
GET /api/users?status=active&role=admin
```

### Sorting
```
GET /api/products?sort=price,asc
GET /api/users?sort=createdAt,desc
```

### Pagination
```
GET /api/users?page=0&size=20
GET /api/products?offset=40&limit=20
```

### Searching
```
GET /api/users?search=john
GET /api/products?query=laptop
```

## Versioning

Include API version in the URL path:

```
GET /api/v1/users
GET /api/v2/users
```

Alternative (header-based versioning):
```
GET /api/users
Header: Accept: application/vnd.api.v1+json
```

## Special Operations

For operations that don't fit CRUD, use clear action names as a sub-resource:

```
POST /api/users/{id}/activate
POST /api/orders/{id}/cancel
POST /api/invoices/{id}/send
POST /api/users/{id}/reset-password
```

## Examples Summary

```java
// Good examples
@GetMapping("/api/user-profiles")
@PostMapping("/api/product-categories")
@PutMapping("/api/order-items/{id}")
@DeleteMapping("/api/shopping-carts/{cartId}/items/{itemId}")

// Bad examples (avoid these)
@GetMapping("/api/getUserProfile")        // Don't use verbs
@PostMapping("/api/Product_Categories")   // Don't use snake_case or PascalCase
@GetMapping("/api/user/get/{id}")        // Don't use verbs in path
```

## Best Practices Checklist

- [ ] Use kebab-case for URLs
- [ ] Use nouns to represent resources
- [ ] Use plural nouns for collections
- [ ] Use appropriate HTTP methods (GET, POST, PUT, PATCH, DELETE)
- [ ] Keep URLs simple and intuitive
- [ ] Use query parameters for filtering and pagination
- [ ] Limit nested resource depth to 2-3 levels
- [ ] Include API versioning
- [ ] Return appropriate HTTP status codes
- [ ] Be consistent across all endpoints
