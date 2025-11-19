package com.civicissue.Dto;

import com.civicissue.Entity.NotificationEntity;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class NotificationDtoRes {
    
    private Long id;
    private String message;
    private NotificationEntity.NotificationType type;
    private Boolean isRead;
    private LocalDateTime createdAt;
    
    // Issue info (if notification is issue-related)
    private Long issueId;
    private String issueTitle;
    
    // User info
    private Long userId;
}

