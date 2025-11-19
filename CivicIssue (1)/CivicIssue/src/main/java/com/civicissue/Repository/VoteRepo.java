package com.civicissue.Repository;

import com.civicissue.Entity.IssueEntity;
import com.civicissue.Entity.UserEntity;
import com.civicissue.Entity.VoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VoteRepo extends JpaRepository<VoteEntity, Long> {

    // Find all votes for a specific issue
    List<VoteEntity> findByIssue(IssueEntity issue);

    // Find all votes by a specific user
    List<VoteEntity> findByUser(UserEntity user);

    // Find vote by issue and user (to check if user already voted)
    Optional<VoteEntity> findByIssueAndUser(IssueEntity issue, UserEntity user);

    // Count votes by issue and vote type
    long countByIssueAndVoteType(IssueEntity issue, VoteEntity.VoteType voteType);

    // Count upvotes for an issue
    @Query("SELECT COUNT(v) FROM VoteEntity v WHERE v.issue = :issue AND v.voteType = 'UP'")
    long countUpvotesByIssue(@Param("issue") IssueEntity issue);

    // Count downvotes for an issue
    @Query("SELECT COUNT(v) FROM VoteEntity v WHERE v.issue = :issue AND v.voteType = 'DOWN'")
    long countDownvotesByIssue(@Param("issue") IssueEntity issue);

    // Calculate vote score (upvotes - downvotes) for an issue
    @Query("SELECT COUNT(CASE WHEN v.voteType = 'UP' THEN 1 END) - " +
           "COUNT(CASE WHEN v.voteType = 'DOWN' THEN 1 END) " +
           "FROM VoteEntity v WHERE v.issue = :issue")
    Long calculateVoteScore(@Param("issue") IssueEntity issue);

    // Delete vote by issue and user (for updating/changing vote)
    void deleteByIssueAndUser(IssueEntity issue, UserEntity user);

    // Delete all votes for a specific issue
    void deleteByIssue(IssueEntity issue);

    // Delete all votes by a specific user
    void deleteByUser(UserEntity user);
}

