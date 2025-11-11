package com.example.apiguidelines.service;

import com.example.apiguidelines.dto.request.CreateUserRequest;
import com.example.apiguidelines.dto.request.UpdateUserRequest;
import com.example.apiguidelines.dto.response.UserDto;
import com.example.apiguidelines.exception.InvalidOperationException;
import com.example.apiguidelines.exception.ResourceAlreadyExistsException;
import com.example.apiguidelines.exception.ResourceNotFoundException;
import com.example.apiguidelines.mapper.UserMapper;
import com.example.apiguidelines.model.entity.User;
import com.example.apiguidelines.model.enums.UserStatus;
import com.example.apiguidelines.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service layer for user business logic.
 * Handles all user-related operations and business rules.
 */
@Service
@Transactional
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                      UserMapper userMapper,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Get all users.
     */
    @Transactional(readOnly = true)
    public List<UserDto> getAllUsers() {
        log.debug("Fetching all users");
        return userRepository.findAll()
                .stream()
                .map(userMapper::toDto)
                .collect(Collectors.toList());
    }

    /**
     * Get user by ID.
     */
    @Transactional(readOnly = true)
    public UserDto getUserById(Long id) {
        log.debug("Fetching user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        return userMapper.toDto(user);
    }

    /**
     * Create a new user.
     * Validates business rules: username and email must be unique.
     */
    public UserDto createUser(CreateUserRequest request) {
        log.debug("Creating user with username: {}", request.getUsername());

        // Business validation
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResourceAlreadyExistsException("User", request.getUsername());
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResourceAlreadyExistsException("User email", request.getEmail());
        }

        // Create and save user
        User user = userMapper.toEntity(request);

        // Hash password (NEVER store plain text passwords)
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        user = userRepository.save(user);

        log.info("User created successfully with ID: {}", user.getId());
        return userMapper.toDto(user);
    }

    /**
     * Update existing user.
     */
    public UserDto updateUser(Long id, UpdateUserRequest request) {
        log.debug("Updating user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        // Business rule: email must remain unique
        if (!user.getEmail().equals(request.getEmail()) &&
            userRepository.existsByEmail(request.getEmail())) {
            throw new ResourceAlreadyExistsException("User email", request.getEmail());
        }

        // Update fields
        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
        user.setAge(request.getAge());

        user = userRepository.save(user);

        log.info("User updated successfully with ID: {}", id);
        return userMapper.toDto(user);
    }

    /**
     * Delete user.
     */
    public void deleteUser(Long id) {
        log.debug("Deleting user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        // Business rule: cannot delete suspended users (example business logic)
        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw new InvalidOperationException("Cannot delete suspended user. Please activate first.");
        }

        userRepository.delete(user);

        log.info("User deleted successfully with ID: {}", id);
    }

    /**
     * Activate user account.
     */
    public UserDto activateUser(Long id) {
        log.debug("Activating user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new InvalidOperationException("User is already active");
        }

        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);

        log.info("User activated successfully with ID: {}", id);
        return userMapper.toDto(user);
    }

    /**
     * Suspend user account.
     */
    public UserDto suspendUser(Long id) {
        log.debug("Suspending user with ID: {}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id.toString()));

        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw new InvalidOperationException("User is already suspended");
        }

        user.setStatus(UserStatus.SUSPENDED);
        user = userRepository.save(user);

        log.info("User suspended successfully with ID: {}", id);
        return userMapper.toDto(user);
    }
}
