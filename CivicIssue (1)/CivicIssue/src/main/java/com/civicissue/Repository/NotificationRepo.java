package com.civicissue.Repository;

import com.civicissue.Entity.NotificationEntity;
import com.civicissue.Entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface NotificationRepo extends JpaRepository<NotificationEntity, Long> {

    // Find all notifications for a specific user
    List<NotificationEntity> findByUser(UserEntity user);

    // Find notifications by user ordered by creation date (newest first)
    List<NotificationEntity> findByUserOrderByCreatedAtDesc(UserEntity user);

    // Find unread notifications for a user
    List<NotificationEntity> findByUserAndIsReadFalse(UserEntity user);

    // Find read notifications for a user
    List<NotificationEntity> findByUserAndIsReadTrue(UserEntity user);

    // Count unread notifications for a user
    long countByUserAndIsReadFalse(UserEntity user);

    // Find notifications by user and type
    List<NotificationEntity> findByUserAndType(
            UserEntity user,
            NotificationEntity.NotificationType type
    );

    // Find unread notifications by type
    List<NotificationEntity> findByUserAndTypeAndIsReadFalse(
            UserEntity user,
            NotificationEntity.NotificationType type
    );

    // Delete all read notifications for a user (cleanup)
    void deleteByUserAndIsReadTrue(UserEntity user);

    // Delete all notifications for a user
    void deleteByUser(UserEntity user);

    // Mark all notifications as read for a user
    @Modifying
    @Transactional
    @Query("UPDATE NotificationEntity n SET n.isRead = true WHERE n.user = :user AND n.isRead = false")
    void markAllAsReadByUser(@Param("user") UserEntity user);
}

