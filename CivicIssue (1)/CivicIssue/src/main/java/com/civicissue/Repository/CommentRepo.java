package com.civicissue.Repository;

import com.civicissue.Entity.CommentEntity;
import com.civicissue.Entity.IssueEntity;
import com.civicissue.Entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentRepo extends JpaRepository<CommentEntity, Long> {

    // Find all comments for a specific issue
    List<CommentEntity> findByIssue(IssueEntity issue);

    // Find all comments by a specific user
    List<CommentEntity> findByUser(UserEntity user);

    // Find comments for an issue ordered by creation date (newest first)
    List<CommentEntity> findByIssueOrderByCreatedAtDesc(IssueEntity issue);

    // Find comments for an issue ordered by creation date (oldest first)
    List<CommentEntity> findByIssueOrderByCreatedAtAsc(IssueEntity issue);

    // Count comments for a specific issue
    long countByIssue(IssueEntity issue);

    // Find comment by issue and user (for checking if user already commented)
    Optional<CommentEntity> findByIssueAndUser(IssueEntity issue, UserEntity user);

    // Delete all comments for a specific issue
    void deleteByIssue(IssueEntity issue);

    // Delete all comments by a specific user
    void deleteByUser(UserEntity user);
}

