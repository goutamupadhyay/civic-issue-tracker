package com.civicissue.Controller;

import com.civicissue.Dto.IssueDtoRes;
import com.civicissue.Dto.UserDtoReq;
import com.civicissue.Dto.UserDtoRes;
import com.civicissue.Entity.IssueEntity;
import com.civicissue.Service.IssueService;
import com.civicissue.Service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private IssueService issueService;

    @Autowired
    private UserService userService;

    // ✅ Check if user is admin
    private boolean isAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    // ✅ Check if user is staff (Admin or Municipal)
    private boolean isStaff() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || 
                              a.getAuthority().equals("ROLE_MUNICIPAL"));
    }

    // ✅ Get all issues (with filters) - Admin and Municipal
    @GetMapping("/issues")
    public ResponseEntity<?> getAllIssues(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "category", required = false) String category) {

        if (!isStaff()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Staff access required");
        }

        IssueEntity.IssueStatus statusEnum = null;
        if (status != null && !status.isEmpty()) {
            try {
                statusEnum = IssueEntity.IssueStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
            }
        }

        IssueEntity.IssueCategory categoryEnum = null;
        if (category != null && !category.isEmpty()) {
            try {
                categoryEnum = IssueEntity.IssueCategory.valueOf(category.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
            }
        }

        List<IssueDtoRes> issues = issueService.getAllIssues(statusEnum, categoryEnum);
        return ResponseEntity.ok(issues);
    }

    // ✅ Update issue status (Admin and Municipal)
    @PutMapping("/issues/{id}/status")
    public ResponseEntity<?> updateIssueStatus(
            @PathVariable Long id,
            @RequestParam("status") String status,
            @RequestParam(value = "assignedTo", required = false) String assignedTo) {

        if (!isStaff()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Staff access required");
        }

        try {
            IssueEntity.IssueStatus statusEnum = IssueEntity.IssueStatus.valueOf(status.toUpperCase());
            IssueDtoRes updated = issueService.updateIssueStatus(id, statusEnum, assignedTo);
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid status");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    // ✅ Assign issue to staff member (Admin and Municipal)
    @PutMapping("/issues/{id}/assign")
    public ResponseEntity<?> assignIssue(
            @PathVariable Long id,
            @RequestParam("assignedTo") String assignedToEmail) {

        if (!isStaff()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Staff access required");
        }

        try {
            IssueDtoRes issue = issueService.getIssueById(id, null, null);
            IssueDtoRes updated = issueService.updateIssueStatus(
                    id, issue.getStatus(), assignedToEmail);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    // ✅ Create admin user
    @PostMapping("/users")
    public ResponseEntity<?> createAdminUser(@RequestBody UserDtoReq dto) {
        if (!isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Admin access required");
        }

        try {
            UserDtoRes admin = userService.createAdminUser(dto);
            return ResponseEntity.status(HttpStatus.CREATED).body(admin);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // ✅ Get statistics/reports
    @GetMapping("/statistics")
    public ResponseEntity<?> getStatistics() {
        if (!isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Admin access required");
        }

        try {
            List<IssueDtoRes> allIssues = issueService.getAllIssues(null, null);
            
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalIssues", allIssues.size());
            
            long received = allIssues.stream()
                    .filter(i -> i.getStatus() == IssueEntity.IssueStatus.RECEIVED)
                    .count();
            long inProgress = allIssues.stream()
                    .filter(i -> i.getStatus() == IssueEntity.IssueStatus.IN_PROGRESS)
                    .count();
            long resolved = allIssues.stream()
                    .filter(i -> i.getStatus() == IssueEntity.IssueStatus.RESOLVED)
                    .count();
            long closed = allIssues.stream()
                    .filter(i -> i.getStatus() == IssueEntity.IssueStatus.CLOSED)
                    .count();
            
            stats.put("received", received);
            stats.put("inProgress", inProgress);
            stats.put("resolved", resolved);
            stats.put("closed", closed);
            
            // Category breakdown
            Map<String, Long> categoryStats = new HashMap<>();
            for (IssueEntity.IssueCategory cat : IssueEntity.IssueCategory.values()) {
                long count = allIssues.stream()
                        .filter(i -> i.getCategory() == cat)
                        .count();
                categoryStats.put(cat.name(), count);
            }
            stats.put("byCategory", categoryStats);
            
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error generating statistics: " + e.getMessage());
        }
    }

    // ========================================
    // MUNICIPAL ACCOUNT MANAGEMENT
    // ========================================

    // ✅ Get all municipal accounts
    @GetMapping("/municipal-accounts")
    public ResponseEntity<?> getAllMunicipalAccounts() {
        if (!isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Admin access required");
        }

        try {
            List<UserDtoRes> accounts = userService.getAllMunicipalAccounts();
            return ResponseEntity.ok(accounts);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error fetching municipal accounts: " + e.getMessage());
        }
    }

    // ✅ Update municipal account status (Approve, Pause, Reject)
    @PutMapping("/municipal-accounts/{userId}/status")
    public ResponseEntity<?> updateMunicipalAccountStatus(
            @PathVariable Long userId,
            @RequestParam("status") String status) {
        
        if (!isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Admin access required");
        }

        try {
            com.civicissue.Entity.UserEntity.AccountStatus accountStatus = 
                com.civicissue.Entity.UserEntity.AccountStatus.valueOf(status.toUpperCase());
            
            UserDtoRes updated = userService.updateAccountStatus(userId, accountStatus);
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Invalid status. Use: ACTIVE, PENDING, PAUSED, or REJECTED");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    // ✅ Delete municipal account
    @DeleteMapping("/municipal-accounts/{userId}")
    public ResponseEntity<?> deleteMunicipalAccount(@PathVariable Long userId) {
        if (!isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Admin access required");
        }

        try {
            userService.deleteUserAccount(userId);
            return ResponseEntity.ok("Municipal account deleted successfully");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    // ========================================
    // ISSUE VERIFICATION & MANAGEMENT
    // ========================================

    // ✅ Delete issue and notify user
    @DeleteMapping("/issues/{id}")
    public ResponseEntity<?> deleteIssueAsAdmin(
            @PathVariable Long id,
            @RequestParam(value = "reason", required = false) String reason) {
        
        if (!isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Admin access required");
        }

        try {
            issueService.deleteIssueByAdmin(id, reason != null ? reason : "Issue marked as invalid");
            return ResponseEntity.ok("Issue deleted and user notified");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }
}

