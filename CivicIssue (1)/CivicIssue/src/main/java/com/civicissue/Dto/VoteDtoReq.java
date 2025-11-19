package com.civicissue.Dto;

import com.civicissue.Entity.VoteEntity;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class VoteDtoReq {
    
    @NotNull(message = "Issue ID is required")
    private Long issueId;

    @NotNull(message = "Vote type is required")
    private VoteEntity.VoteType voteType; // UP or DOWN
}

