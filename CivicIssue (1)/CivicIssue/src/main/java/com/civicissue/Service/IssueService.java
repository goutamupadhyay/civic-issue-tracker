package com.civicissue.Service;

import com.civicissue.Dto.IssueDtoReq;
import com.civicissue.Dto.IssueDtoRes;
import com.civicissue.Entity.IssueEntity;
import com.civicissue.Entity.UserEntity;
import com.civicissue.Repository.CommentRepo;
import com.civicissue.Repository.IssueRepo;
import com.civicissue.Repository.UserRepo;
import com.civicissue.Repository.VoteRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class IssueService {

    @Autowired
    private IssueRepo issueRepo;

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private CommentRepo commentRepo;

    @Autowired
    private VoteRepo voteRepo;

    @Autowired
    private NotificationService notificationService;

    @Value("${app.issue.radius-km:20}")
    private Double defaultRadiusKm;

    // ---------------------------------------------------
    // ✅ CREATE ISSUE
    // ---------------------------------------------------
    @Transactional
    public IssueDtoRes createIssue(IssueDtoReq dto, String userEmail) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        IssueEntity issue = IssueEntity.builder()
                .title(dto.getTitle())
                .description(dto.getDescription())
                .category(dto.getCategory())
                .latitude(dto.getLatitude())
                .longitude(dto.getLongitude())
                .address(dto.getAddress())
                .status(IssueEntity.IssueStatus.RECEIVED)
                .priority(0) // Initial priority, will be calculated based on votes
                .reportedBy(user)
                .images(dto.getImagePaths() != null ? dto.getImagePaths() : List.of())
                .build();

        IssueEntity saved = issueRepo.save(issue);

        // Create notification for admins (optional - can be implemented later)
        // notificationService.notifyAdminsAboutNewIssue(saved);

        return toResponse(saved, null);
    }

    // ---------------------------------------------------
    // ✅ GET ISSUE BY ID
    // ---------------------------------------------------
    public IssueDtoRes getIssueById(Long id, Double userLat, Double userLon) {
        IssueEntity issue = issueRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        Double distance = null;
        if (userLat != null && userLon != null) {
            distance = calculateDistance(userLat, userLon, issue.getLatitude(), issue.getLongitude());
        }

        return toResponse(issue, distance);
    }

    // ---------------------------------------------------
    // ✅ GET NEARBY ISSUES (within radius)
    // ---------------------------------------------------
    public List<IssueDtoRes> getNearbyIssues(Double latitude, Double longitude, Double radiusKm) {
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Latitude and longitude are required");
        }

        Double radius = radiusKm != null ? radiusKm : defaultRadiusKm;
        List<IssueEntity> issues = issueRepo.findNearbyIssues(latitude, longitude, radius);

        return issues.stream()
                .map(issue -> {
                    Double distance = calculateDistance(latitude, longitude, issue.getLatitude(), issue.getLongitude());
                    return toResponse(issue, distance);
                })
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------
    // ✅ GET NEARBY ISSUES WITH FILTERS
    // ---------------------------------------------------
    public List<IssueDtoRes> getNearbyIssuesWithFilters(
            Double latitude, Double longitude, Double radiusKm,
            IssueEntity.IssueStatus status, IssueEntity.IssueCategory category) {

        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Latitude and longitude are required");
        }

        Double radius = radiusKm != null ? radiusKm : defaultRadiusKm;
        List<IssueEntity> issues;

        if (status != null && category != null) {
            issues = issueRepo.findNearbyIssuesByStatusAndCategory(
                    latitude, longitude, radius, status.name(), category.name());
        } else if (status != null) {
            issues = issueRepo.findNearbyIssuesByStatus(
                    latitude, longitude, radius, status.name());
        } else if (category != null) {
            issues = issueRepo.findNearbyIssuesByCategory(
                    latitude, longitude, radius, category.name());
        } else {
            issues = issueRepo.findNearbyIssues(latitude, longitude, radius);
        }

        return issues.stream()
                .map(issue -> {
                    Double distance = calculateDistance(latitude, longitude, issue.getLatitude(), issue.getLongitude());
                    return toResponse(issue, distance);
                })
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------
    // ✅ GET USER'S OWN ISSUES
    // ---------------------------------------------------
    public List<IssueDtoRes> getUserIssues(String userEmail) {
        UserEntity user = userRepo.findByEmail(userEmail)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<IssueEntity> issues = issueRepo.findByReportedBy(user);

        return issues.stream()
                .map(issue -> toResponse(issue, null))
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------
    // ✅ GET ALL ISSUES (for admin)
    // ---------------------------------------------------
    public List<IssueDtoRes> getAllIssues(IssueEntity.IssueStatus status, IssueEntity.IssueCategory category) {
        List<IssueEntity> issues;

        if (status != null && category != null) {
            issues = issueRepo.findByStatusAndCategory(status, category);
        } else if (status != null) {
            issues = issueRepo.findByStatus(status);
        } else if (category != null) {
            issues = issueRepo.findByCategory(category);
        } else {
            issues = issueRepo.findAll();
        }

        return issues.stream()
                .map(issue -> toResponse(issue, null))
                .collect(Collectors.toList());
    }

    // ---------------------------------------------------
    // ✅ UPDATE ISSUE STATUS (Admin only)
    // ---------------------------------------------------
    @Transactional
    public IssueDtoRes updateIssueStatus(Long issueId, IssueEntity.IssueStatus newStatus, String assignedTo) {
        IssueEntity issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        IssueEntity.IssueStatus oldStatus = issue.getStatus();
        issue.setStatus(newStatus);
        
        if (assignedTo != null && !assignedTo.isEmpty()) {
            issue.setAssignedTo(assignedTo);
        }

        IssueEntity saved = issueRepo.save(issue);

        // Notify reporter about status change
        notificationService.createIssueStatusChangeNotification(saved, oldStatus, newStatus);

        // Recalculate priority based on votes
        updateIssuePriority(saved.getId());

        return toResponse(saved, null);
    }

    // ---------------------------------------------------
    // ✅ UPDATE ISSUE PRIORITY
    // ---------------------------------------------------
    @Transactional
    public void updateIssuePriority(Long issueId) {
        IssueEntity issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        Long voteScore = voteRepo.calculateVoteScore(issue);
        Long commentCount = commentRepo.countByIssue(issue);

        // Priority calculation: vote score + comment count
        // Higher priority = more urgent/important
        int priority = (voteScore != null ? voteScore.intValue() : 0) + 
                      (commentCount != null ? commentCount.intValue() : 0);

        issue.setPriority(priority);
        issueRepo.save(issue);
    }

    // ---------------------------------------------------
    // ✅ DELETE ISSUE
    // ---------------------------------------------------
    @Transactional
    public void deleteIssue(Long issueId) {
        IssueEntity issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        issueRepo.delete(issue);
    }

    // ---------------------------------------------------
    // ✅ DELETE ISSUE BY ADMIN (with notification)
    // ---------------------------------------------------
    @Transactional
    public void deleteIssueByAdmin(Long issueId, String reason) {
        IssueEntity issue = issueRepo.findById(issueId)
                .orElseThrow(() -> new RuntimeException("Issue not found"));

        UserEntity reporter = issue.getReportedBy();
        
        // Notify the user about issue deletion
        String notificationMessage = String.format(
            "Your issue '%s' has been deleted by an administrator. Reason: %s",
            issue.getTitle(),
            reason
        );
        
        notificationService.createNotification(
            reporter,
            notificationMessage,
            com.civicissue.Entity.NotificationEntity.NotificationType.ISSUE_STATUS_CHANGED,
            null  // Issue will be deleted, so no reference
        );

        issueRepo.delete(issue);
    }

    // ---------------------------------------------------
    // ✅ ENTITY → DTO
    // ---------------------------------------------------
    private IssueDtoRes toResponse(IssueEntity issue, Double distanceKm) {
        Long upvoteCount = voteRepo.countUpvotesByIssue(issue);
        Long downvoteCount = voteRepo.countDownvotesByIssue(issue);
        Long voteScore = voteRepo.calculateVoteScore(issue);
        Long commentCount = commentRepo.countByIssue(issue);

        return IssueDtoRes.builder()
                .id(issue.getId())
                .title(issue.getTitle())
                .description(issue.getDescription())
                .category(issue.getCategory())
                .latitude(issue.getLatitude())
                .longitude(issue.getLongitude())
                .address(issue.getAddress())
                .status(issue.getStatus())
                .priority(issue.getPriority())
                .assignedTo(issue.getAssignedTo())
                .createdAt(issue.getCreatedAt())
                .updatedAt(issue.getUpdatedAt())
                .reportedById(issue.getReportedBy().getId())
                .reportedByName(issue.getReportedBy().getFullName())
                .reportedByEmail(issue.getReportedBy().getEmail())
                .images(issue.getImages() != null ? issue.getImages() : List.of())
                .commentCount(commentCount)
                .upvoteCount(upvoteCount)
                .downvoteCount(downvoteCount)
                .voteScore(voteScore)
                .distanceKm(distanceKm)
                .build();
    }

    // ---------------------------------------------------
    // ✅ CALCULATE DISTANCE (Haversine formula)
    // ---------------------------------------------------
    private Double calculateDistance(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return null;
        }

        final int R = 6371; // Earth's radius in kilometers

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return R * c; // Distance in kilometers
    }
}

