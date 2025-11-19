package com.civicissue.Dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class CommentDtoRes {
    
    private Long id;
    private String content;
    private LocalDateTime createdAt;
    
    // User info
    private Long userId;
    private String userName;
    private String userEmail;
    
    // Issue info
    private Long issueId;
    private String issueTitle;
}

