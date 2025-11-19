package com.civicissue.Repository;

import com.civicissue.Entity.IssueEntity;
import com.civicissue.Entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IssueRepo extends JpaRepository<IssueEntity, Long> {

    // Find all issues by status
    List<IssueEntity> findByStatus(IssueEntity.IssueStatus status);

    // Find all issues by category
    List<IssueEntity> findByCategory(IssueEntity.IssueCategory category);

    // Find issues by status and category
    List<IssueEntity> findByStatusAndCategory(
            IssueEntity.IssueStatus status,
            IssueEntity.IssueCategory category
    );

    // Find issues reported by a specific user
    List<IssueEntity> findByReportedBy(UserEntity user);

    // Find issues assigned to a specific staff member
    List<IssueEntity> findByAssignedTo(String assignedToEmail);

    // Find issues by status and assigned to
    List<IssueEntity> findByStatusAndAssignedTo(
            IssueEntity.IssueStatus status,
            String assignedToEmail
    );

    // Find nearby issues within radius (using Haversine formula)
    // Radius is in kilometers (default: 20km)
    // Formula: 6371 is Earth's radius in km
    // Explicitly exclude NULL coordinates to ensure all valid issues are returned
    @Query(value = "SELECT * FROM issues WHERE " +
            "latitude IS NOT NULL AND longitude IS NOT NULL AND " +
            "(6371 * acos(cos(radians(:lat)) * cos(radians(latitude)) * " +
            "cos(radians(longitude) - radians(:lon)) + " +
            "sin(radians(:lat)) * sin(radians(latitude)))) <= :radiusKm",
            nativeQuery = true)
    List<IssueEntity> findNearbyIssues(
            @Param("lat") Double latitude,
            @Param("lon") Double longitude,
            @Param("radiusKm") Double radiusKm
    );

    // Find nearby issues with status filter
    @Query(value = "SELECT * FROM issues WHERE " +
            "latitude IS NOT NULL AND longitude IS NOT NULL AND " +
            "status = :status AND " +
            "(6371 * acos(cos(radians(:lat)) * cos(radians(latitude)) * " +
            "cos(radians(longitude) - radians(:lon)) + " +
            "sin(radians(:lat)) * sin(radians(latitude)))) <= :radiusKm",
            nativeQuery = true)
    List<IssueEntity> findNearbyIssuesByStatus(
            @Param("lat") Double latitude,
            @Param("lon") Double longitude,
            @Param("radiusKm") Double radiusKm,
            @Param("status") String status
    );

    // Find nearby issues with category filter
    @Query(value = "SELECT * FROM issues WHERE " +
            "latitude IS NOT NULL AND longitude IS NOT NULL AND " +
            "category = :category AND " +
            "(6371 * acos(cos(radians(:lat)) * cos(radians(latitude)) * " +
            "cos(radians(longitude) - radians(:lon)) + " +
            "sin(radians(:lat)) * sin(radians(latitude)))) <= :radiusKm",
            nativeQuery = true)
    List<IssueEntity> findNearbyIssuesByCategory(
            @Param("lat") Double latitude,
            @Param("lon") Double longitude,
            @Param("radiusKm") Double radiusKm,
            @Param("category") String category
    );

    // Find nearby issues with both status and category filters
    @Query(value = "SELECT * FROM issues WHERE " +
            "latitude IS NOT NULL AND longitude IS NOT NULL AND " +
            "status = :status AND category = :category AND " +
            "(6371 * acos(cos(radians(:lat)) * cos(radians(latitude)) * " +
            "cos(radians(longitude) - radians(:lon)) + " +
            "sin(radians(:lat)) * sin(radians(latitude)))) <= :radiusKm",
            nativeQuery = true)
    List<IssueEntity> findNearbyIssuesByStatusAndCategory(
            @Param("lat") Double latitude,
            @Param("lon") Double longitude,
            @Param("radiusKm") Double radiusKm,
            @Param("status") String status,
            @Param("category") String category
    );

    // Count issues by status
    long countByStatus(IssueEntity.IssueStatus status);

    // Count issues by category
    long countByCategory(IssueEntity.IssueCategory category);

    // Find issues ordered by priority (highest first)
    List<IssueEntity> findByOrderByPriorityDesc();

    // Find issues by status ordered by priority
    List<IssueEntity> findByStatusOrderByPriorityDesc(IssueEntity.IssueStatus status);
}

