package com.civicissue.Dto;

import com.civicissue.Entity.VoteEntity;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class VoteDtoRes {
    
    private Long id;
    private VoteEntity.VoteType voteType;
    private LocalDateTime createdAt;
    
    // Issue info
    private Long issueId;
    private String issueTitle;
    
    // User info
    private Long userId;
    private String userName;
    
    // Vote statistics for the issue
    private Long upvoteCount;
    private Long downvoteCount;
    private Long voteScore;
}

