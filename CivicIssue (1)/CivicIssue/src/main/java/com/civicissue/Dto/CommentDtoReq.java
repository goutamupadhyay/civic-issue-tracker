package com.civicissue.Dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class CommentDtoReq {
    
    @NotNull(message = "Issue ID is required")
    private Long issueId;

    @NotBlank(message = "Comment content is required")
    private String content;
}

