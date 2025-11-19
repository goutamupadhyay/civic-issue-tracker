package com.civicissue.Service;

import com.civicissue.Dto.CommentDtoReq;
import com.civicissue.Dto.CommentDtoRes;
import com.civicissue.Entity.CommentEntity;
import com.civicissue.Entity.IssueEntity;
import com.civicissue.Entity.UserEntity;
import com.civicissue.Repository.CommentRepo;
import com.civicissue.Repository.IssueRepo;
import com.civicissue.Repository.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CommentService {

    @Autowired
    private CommentRepo commentRepo;

    @Autowired
    private IssueRepo issueRepo;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private IssueService issueService;

    @Autowired
    private NotificationService notificationService;

    // ---------------------------------------------------
    // ✅ ADD COMMENT
    // ---------------------------------------------------
    @Transactional
    public CommentDtoRes addComment(CommentDtoReq dto, String userEmail) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        IssueEntity issue = issueRepo.findById(dto.getIssueId())
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        CommentEntity comment = CommentEntity.builder()
                .content(dto.getContent())
                .issue(issue)
                .user(user)
                .build();

        CommentEntity saved = commentRepo.save(comment);

        // Update issue priority (comments increase priority)
        issueService.updateIssuePriority(issue.getId());

        // Notify issue reporter about new comment
        if (!user.getEmail().equals(issue.getReportedBy().getEmail())) {
            notificationService.createNewCommentNotification(saved);
        }

        return toResponse(saved);
    }

    // ---------------------------------------------------
    // ✅ GET COMMENTS BY ISSUE
    // ---------------------------------------------------
    public List<CommentDtoRes> getCommentsByIssue(Long issueId) {
        IssueEntity issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        List<CommentEntity> comments = commentRepo.findByIssueOrderByCreatedAtDesc(issue);

        return comments.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------
    // ✅ DELETE COMMENT
    // ---------------------------------------------------
    @Transactional
    public void deleteComment(Long commentId, String userEmail) {
        CommentEntity comment = commentRepo.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        // Check if user owns the comment or is admin
        if (!comment.getUser().getEmail().equals(userEmail) && 
            !userRepo.findByEmail(userEmail).orElseThrow().getRole().equals("ADMIN")) {
            throw new RuntimeException("You don't have permission to delete this comment");
        }

        IssueEntity issue = comment.getIssue();
        commentRepo.delete(comment);

        // Update issue priority after comment deletion
        issueService.updateIssuePriority(issue.getId());
    }

    // ---------------------------------------------------
    // ✅ GET COMMENT BY ID
    // ---------------------------------------------------
    public CommentDtoRes getCommentById(Long commentId) {
        CommentEntity comment = commentRepo.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        return toResponse(comment);
    }

    // ---------------------------------------------------
    // ✅ ENTITY → DTO
    // ---------------------------------------------------
    private CommentDtoRes toResponse(CommentEntity comment) {
        return CommentDtoRes.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .createdAt(comment.getCreatedAt())
                .userId(comment.getUser().getId())
                .userName(comment.getUser().getFullName())
                .userEmail(comment.getUser().getEmail())
                .issueId(comment.getIssue().getId())
                .issueTitle(comment.getIssue().getTitle())
                .build();
    }
}

