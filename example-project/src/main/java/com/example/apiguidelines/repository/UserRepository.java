package com.example.apiguidelines.repository;

import com.example.apiguidelines.model.entity.User;
import com.example.apiguidelines.model.enums.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for User entity.
 * Provides database access methods.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Find user by username.
     */
    Optional<User> findByUsername(String username);

    /**
     * Find user by email.
     */
    Optional<User> findByEmail(String email);

    /**
     * Check if username exists.
     */
    boolean existsByUsername(String username);

    /**
     * Check if email exists.
     */
    boolean existsByEmail(String email);

    /**
     * Find all users with specific status.
     */
    List<User> findByStatus(UserStatus status);

    /**
     * Find users created after specific date.
     */
    @Query("SELECT u FROM User u WHERE u.createdAt >= :date")
    List<User> findUsersCreatedAfter(@Param("date") LocalDateTime date);

    /**
     * Find users by status and created after date.
     */
    @Query("SELECT u FROM User u WHERE u.status = :status AND u.createdAt >= :date")
    List<User> findByStatusAndCreatedAfter(
        @Param("status") UserStatus status,
        @Param("date") LocalDateTime date
    );
}
