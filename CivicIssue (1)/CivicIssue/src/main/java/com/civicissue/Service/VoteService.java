package com.civicissue.Service;

import com.civicissue.Dto.VoteDtoReq;
import com.civicissue.Dto.VoteDtoRes;
import com.civicissue.Entity.IssueEntity;
import com.civicissue.Entity.UserEntity;
import com.civicissue.Entity.VoteEntity;
import com.civicissue.Repository.IssueRepo;
import com.civicissue.Repository.UserRepo;
import com.civicissue.Repository.VoteRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VoteService {

    @Autowired
    private VoteRepo voteRepo;

    @Autowired
    private IssueRepo issueRepo;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private IssueService issueService;

    // ---------------------------------------------------
    // ✅ VOTE ON ISSUE
    // ---------------------------------------------------
    @Transactional
    public VoteDtoRes voteOnIssue(VoteDtoReq dto, String userEmail) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        IssueEntity issue = issueRepo.findById(dto.getIssueId())
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        // Check if user already voted
        VoteEntity existingVote = voteRepo.findByIssueAndUser(issue, user).orElse(null);

        VoteEntity vote;
        if (existingVote != null) {
            // Update existing vote if different type
            if (existingVote.getVoteType() != dto.getVoteType()) {
                existingVote.setVoteType(dto.getVoteType());
                vote = voteRepo.save(existingVote);
            } else {
                // Same vote type - remove vote (toggle off)
                voteRepo.delete(existingVote);
                vote = null;
            }
        } else {
            // Create new vote
            vote = VoteEntity.builder()
                    .voteType(dto.getVoteType())
                    .issue(issue)
                    .user(user)
                    .build();
            vote = voteRepo.save(vote);
        }

        // Update issue priority based on votes
        issueService.updateIssuePriority(issue.getId());

        // Return vote response with updated statistics
        return getVoteResponse(issue, vote);
    }

    // ---------------------------------------------------
    // ✅ GET VOTE STATISTICS FOR ISSUE
    // ---------------------------------------------------
    public VoteDtoRes getVoteStatistics(Long issueId) {
        IssueEntity issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        return getVoteResponse(issue, null);
    }

    // ---------------------------------------------------
    // ✅ CHECK IF USER VOTED ON ISSUE
    // ---------------------------------------------------
    public VoteEntity.VoteType getUserVote(Long issueId, String userEmail) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        IssueEntity issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        return voteRepo.findByIssueAndUser(issue, user)
                .map(VoteEntity::getVoteType)
                .orElse(null);
    }

    // ---------------------------------------------------
    // ✅ REMOVE VOTE
    // ---------------------------------------------------
    @Transactional
    public void removeVote(Long issueId, String userEmail) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        IssueEntity issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        voteRepo.deleteByIssueAndUser(issue, user);

        // Update issue priority
        issueService.updateIssuePriority(issue.getId());
    }

    // ---------------------------------------------------
    // ✅ GET VOTE RESPONSE WITH STATISTICS
    // ---------------------------------------------------
    private VoteDtoRes getVoteResponse(IssueEntity issue, VoteEntity vote) {
        Long upvoteCount = voteRepo.countUpvotesByIssue(issue);
        Long downvoteCount = voteRepo.countDownvotesByIssue(issue);
        Long voteScore = voteRepo.calculateVoteScore(issue);

        VoteDtoRes.VoteDtoResBuilder builder = VoteDtoRes.builder()
                .issueId(issue.getId())
                .issueTitle(issue.getTitle())
                .upvoteCount(upvoteCount)
                .downvoteCount(downvoteCount)
                .voteScore(voteScore);

        if (vote != null) {
            builder.id(vote.getId())
                    .voteType(vote.getVoteType())
                    .createdAt(vote.getCreatedAt())
                    .userId(vote.getUser().getId())
                    .userName(vote.getUser().getFullName());
        }

        return builder.build();
    }
}

