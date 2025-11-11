package com.example.apiguidelines.mapper;

import com.example.apiguidelines.dto.request.CreateUserRequest;
import com.example.apiguidelines.dto.response.UserDto;
import com.example.apiguidelines.model.entity.User;
import com.example.apiguidelines.model.enums.UserStatus;
import org.springframework.stereotype.Component;

/**
 * Mapper for converting between User entities and DTOs.
 * Follows best practice of separating entities from API contracts.
 */
@Component
public class UserMapper {

    /**
     * Convert User entity to UserDto for API responses.
     */
    public UserDto toDto(User user) {
        if (user == null) {
            return null;
        }

        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .age(user.getAge())
                .status(user.getStatus().name())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    /**
     * Convert CreateUserRequest to User entity.
     * Note: Password should be encoded before saving (handled in service layer).
     */
    public User toEntity(CreateUserRequest request) {
        if (request == null) {
            return null;
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(request.getPassword()); // Will be encoded in service
        user.setFullName(request.getFullName());
        user.setAge(request.getAge());
        user.setStatus(UserStatus.ACTIVE);

        return user;
    }
}
