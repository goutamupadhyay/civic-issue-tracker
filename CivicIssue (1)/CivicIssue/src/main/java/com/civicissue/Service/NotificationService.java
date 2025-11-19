package com.civicissue.Service;

import com.civicissue.Dto.NotificationDtoRes;
import com.civicissue.Entity.IssueEntity;
import com.civicissue.Entity.NotificationEntity;
import com.civicissue.Entity.UserEntity;
import com.civicissue.Repository.NotificationRepo;
import com.civicissue.Repository.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepo notificationRepo;

    @Autowired
    private UserRepo userRepo;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    // ---------------------------------------------------
    // ✅ CREATE NOTIFICATION
    // ---------------------------------------------------
    @Transactional
    public NotificationEntity createNotification(
            UserEntity user,
            String message,
            NotificationEntity.NotificationType type,
            IssueEntity issue) {

        NotificationEntity notification = NotificationEntity.builder()
                .user(user)
                .message(message)
                .type(type)
                .issue(issue)
                .isRead(false)
                .build();

        NotificationEntity saved = notificationRepo.save(notification);

        // Send email notification if email is configured
        if (mailSender != null && fromEmail != null && !fromEmail.isEmpty()) {
            sendEmailNotification(user, message, issue);
        }

        return saved;
    }

    // ---------------------------------------------------
    // ✅ CREATE ISSUE STATUS CHANGE NOTIFICATION
    // ---------------------------------------------------
    @Transactional
    public void createIssueStatusChangeNotification(
            IssueEntity issue,
            IssueEntity.IssueStatus oldStatus,
            IssueEntity.IssueStatus newStatus) {

        UserEntity reporter = issue.getReportedBy();
        String message = String.format(
                "Your issue '%s' status has been changed from %s to %s",
                issue.getTitle(),
                oldStatus.name(),
                newStatus.name()
        );

        createNotification(reporter, message, NotificationEntity.NotificationType.ISSUE_STATUS_CHANGED, issue);
    }

    // ---------------------------------------------------
    // ✅ CREATE NEW COMMENT NOTIFICATION
    // ---------------------------------------------------
    @Transactional
    public void createNewCommentNotification(com.civicissue.Entity.CommentEntity comment) {
        IssueEntity issue = comment.getIssue();
        UserEntity reporter = issue.getReportedBy();
        UserEntity commenter = comment.getUser();

        // Don't notify if commenter is the reporter
        if (reporter.getEmail().equals(commenter.getEmail())) {
            return;
        }

        String message = String.format(
                "%s commented on your issue '%s'",
                commenter.getFullName(),
                issue.getTitle()
        );

        createNotification(reporter, message, NotificationEntity.NotificationType.NEW_COMMENT, issue);
    }

    // ---------------------------------------------------
    // ✅ CREATE ISSUE ASSIGNED NOTIFICATION
    // ---------------------------------------------------
    @Transactional
    public void createIssueAssignedNotification(IssueEntity issue, String assignedToEmail) {
        UserEntity assignedUser = userRepo.findByEmail(assignedToEmail)
                .orElse(null);

        if (assignedUser != null) {
            String message = String.format(
                    "Issue '%s' has been assigned to you",
                    issue.getTitle()
            );

            createNotification(assignedUser, message, NotificationEntity.NotificationType.ISSUE_ASSIGNED, issue);
        }
    }

    // ---------------------------------------------------
    // ✅ GET USER NOTIFICATIONS
    // ---------------------------------------------------
    public List<NotificationDtoRes> getUserNotifications(String userEmail, Boolean unreadOnly) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<NotificationEntity> notifications;

        if (unreadOnly != null && unreadOnly) {
            notifications = notificationRepo.findByUserAndIsReadFalse(user);
        } else {
            notifications = notificationRepo.findByUserOrderByCreatedAtDesc(user);
        }

        return notifications.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------
    // ✅ MARK NOTIFICATION AS READ
    // ---------------------------------------------------
    @Transactional
    public void markAsRead(Long notificationId, String userEmail) {
        NotificationEntity notification = notificationRepo.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        // Verify ownership
        if (!notification.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("You don't have permission to access this notification");
        }

        notification.setIsRead(true);
        notificationRepo.save(notification);
    }

    // ---------------------------------------------------
    // ✅ MARK ALL NOTIFICATIONS AS READ
    // ---------------------------------------------------
    @Transactional
    public void markAllAsRead(String userEmail) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        notificationRepo.markAllAsReadByUser(user);
    }

    // ---------------------------------------------------
    // ✅ GET UNREAD COUNT
    // ---------------------------------------------------
    public Long getUnreadCount(String userEmail) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        return notificationRepo.countByUserAndIsReadFalse(user);
    }

    // ---------------------------------------------------
    // ✅ DELETE NOTIFICATION
    // ---------------------------------------------------
    @Transactional
    public void deleteNotification(Long notificationId, String userEmail) {
        NotificationEntity notification = notificationRepo.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found"));

        // Verify ownership
        if (!notification.getUser().getEmail().equals(userEmail)) {
            throw new RuntimeException("You don't have permission to delete this notification");
        }

        notificationRepo.delete(notification);
    }

    // ---------------------------------------------------
    // ✅ ENTITY → DTO
    // ---------------------------------------------------
    private NotificationDtoRes toResponse(NotificationEntity notification) {
        NotificationDtoRes.NotificationDtoResBuilder builder = NotificationDtoRes.builder()
                .id(notification.getId())
                .message(notification.getMessage())
                .type(notification.getType())
                .isRead(notification.getIsRead())
                .createdAt(notification.getCreatedAt())
                .userId(notification.getUser().getId());

        if (notification.getIssue() != null) {
            builder.issueId(notification.getIssue().getId())
                    .issueTitle(notification.getIssue().getTitle());
        }

        return builder.build();
    }

    // ---------------------------------------------------
    // ✅ SEND EMAIL NOTIFICATION (Optional)
    // ---------------------------------------------------
    private void sendEmailNotification(UserEntity user, String message, IssueEntity issue) {
        if (mailSender == null || fromEmail == null || fromEmail.isEmpty()) {
            return; // Email not configured
        }

        try {
            SimpleMailMessage email = new SimpleMailMessage();
            email.setFrom(fromEmail);
            email.setTo(user.getEmail());
            email.setSubject("Civic Issue Tracker - Notification");
            
            String body = message;
            if (issue != null) {
                body += "\n\nIssue: " + issue.getTitle();
                body += "\nView issue: http://localhost:8080/issues/" + issue.getId();
            }
            
            email.setText(body);
            mailSender.send(email);
        } catch (Exception e) {
            // Log error but don't fail the notification creation
            System.err.println("Failed to send email notification: " + e.getMessage());
        }
    }
}

