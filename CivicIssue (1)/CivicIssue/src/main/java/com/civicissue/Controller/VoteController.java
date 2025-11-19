package com.civicissue.Controller;

import com.civicissue.Dto.VoteDtoReq;
import com.civicissue.Dto.VoteDtoRes;
import com.civicissue.Entity.VoteEntity;
import com.civicissue.Service.VoteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/votes")
@CrossOrigin(origins = "*")
public class VoteController {

    @Autowired
    private VoteService voteService;

    // ✅ Vote on issue (UP or DOWN)
    @PostMapping
    public ResponseEntity<?> voteOnIssue(@RequestBody VoteDtoReq dto) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            String userEmail = auth.getName();
            VoteDtoRes response = voteService.voteOnIssue(dto, userEmail);
            
            // If vote was removed (toggle off), return 204 No Content
            if (response.getId() == null) {
                return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
            }
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // ✅ Get vote statistics for an issue
    @GetMapping("/issue/{issueId}")
    public ResponseEntity<VoteDtoRes> getVoteStatistics(@PathVariable Long issueId) {
        try {
            VoteDtoRes statistics = voteService.getVoteStatistics(issueId);
            return ResponseEntity.ok(statistics);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    // ✅ Get user's vote on an issue
    @GetMapping("/issue/{issueId}/user")
    public ResponseEntity<?> getUserVote(@PathVariable Long issueId) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            String userEmail = auth.getName();
            VoteEntity.VoteType voteType = voteService.getUserVote(issueId, userEmail);
            
            if (voteType == null) {
                return ResponseEntity.ok("No vote");
            }
            
            return ResponseEntity.ok(voteType.name());
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    // ✅ Remove vote
    @DeleteMapping("/issue/{issueId}")
    public ResponseEntity<String> removeVote(@PathVariable Long issueId) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            String userEmail = auth.getName();
            voteService.removeVote(issueId, userEmail);
            return ResponseEntity.ok("Vote removed successfully");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }
}

