package com.civicissue.Dto;

import com.civicissue.Entity.IssueEntity;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class IssueDtoRes {
    
    private Long id;
    private String title;
    private String description;
    private IssueEntity.IssueCategory category;
    private Double latitude;
    private Double longitude;
    private String address;
    private IssueEntity.IssueStatus status;
    private Integer priority;
    private String assignedTo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // User info
    private Long reportedById;
    private String reportedByName;
    private String reportedByEmail;
    
    // Images
    @Builder.Default
    private List<String> images = new ArrayList<>();
    
    // Statistics
    private Long commentCount;
    private Long upvoteCount;
    private Long downvoteCount;
    private Long voteScore; // upvotes - downvotes
    
    // Distance from user (calculated when fetching nearby issues)
    private Double distanceKm;
}

