package com.flipkart.user.repository;

import com.flipkart.user.entity.User;
import com.flipkart.user.entity.UserRole;
import com.flipkart.user.entity.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByEmail(String email);
    Optional<User> findByPhoneNumber(String phoneNumber);
    Optional<User> findByPasswordResetToken(String token);
    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String phoneNumber);

    Page<User> findByRole(UserRole role, Pageable pageable);
    Page<User> findByStatus(UserStatus status, Pageable pageable);

    @Query("""
            SELECT u FROM User u
            WHERE LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(u.lastName)  LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(u.email)     LIKE LOWER(CONCAT('%', :query, '%'))
           """)
    Page<User> searchUsers(@Param("query") String query, Pageable pageable);

    // ───── BUG FIX: @Modifying queries require @Transactional ─────
    // Without @Transactional Spring throws TransactionRequiredException at runtime.

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.loginAttempts = 0, u.lockedUntil = NULL WHERE u.id = :userId")
    void resetLoginAttempts(@Param("userId") String userId);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.loginAttempts = u.loginAttempts + 1 WHERE u.id = :userId")
    void incrementLoginAttempts(@Param("userId") String userId);

    /**
     * BUG FIX: Direct query to set lockedUntil avoids the stale-entity overwrite problem.
     * Calling entity.setLockedUntil() then save() after incrementLoginAttempts() would
     * overwrite the incremented loginAttempts with the old in-memory value.
     */
    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.lockedUntil = :lockedUntil WHERE u.id = :userId")
    void setLockedUntil(@Param("userId") String userId,
                        @Param("lockedUntil") LocalDateTime lockedUntil);

    @Modifying
    @Transactional
    @Query("""
           UPDATE User u
           SET u.lastLoginAt = :lastLogin,
               u.lastLoginIp  = :ip,
               u.loginAttempts = 0,
               u.lockedUntil   = NULL
           WHERE u.id = :userId
           """)
    void updateLastLogin(@Param("userId") String userId,
                         @Param("lastLogin") LocalDateTime lastLogin,
                         @Param("ip") String ip);

    long countByRole(UserRole role);
    long countByStatus(UserStatus status);
    long countByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
}
