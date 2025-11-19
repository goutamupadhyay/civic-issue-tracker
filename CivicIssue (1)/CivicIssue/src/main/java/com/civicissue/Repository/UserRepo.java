package com.civicissue.Repository;

import com.civicissue.Entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepo extends JpaRepository<UserEntity, Long> {
    
    // Find user by email
    Optional<UserEntity> findByEmail(String email);

    // Find users by role
    List<UserEntity> findByRole(String role);

    // Check if email exists
    boolean existsByEmail(String email);

    // Find users with location set (latitude and longitude not null)
    List<UserEntity> findByLatitudeIsNotNullAndLongitudeIsNotNull();
}
