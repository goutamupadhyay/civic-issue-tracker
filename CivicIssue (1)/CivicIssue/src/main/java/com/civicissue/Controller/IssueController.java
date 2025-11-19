package com.civicissue.Controller;

import com.civicissue.Dto.IssueDtoReq;
import com.civicissue.Dto.IssueDtoRes;
import com.civicissue.Entity.IssueEntity;
import com.civicissue.Service.FileStorageService;
import com.civicissue.Service.IssueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/issues")
@CrossOrigin(origins = "*")
public class IssueController {

    @Autowired
    private IssueService issueService;

    @Autowired
    private FileStorageService fileStorageService;

    // ✅ Create new issue (with image upload)
    @PostMapping
    public ResponseEntity<?> createIssue(
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("category") String category,
            @RequestParam("latitude") Double latitude,
            @RequestParam("longitude") Double longitude,
            @RequestParam(value = "address", required = false) String address,
            @RequestParam(value = "images", required = false) List<MultipartFile> images) {

        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            String userEmail = auth.getName();

            // Store images
            List<String> imagePaths = new ArrayList<>();
            if (images != null && !images.isEmpty()) {
                for (MultipartFile file : images) {
                    if (file != null && !file.isEmpty()) {
                        String path = fileStorageService.storeImage(file);
                        imagePaths.add(path);
                    }
                }
            }

            // Create issue DTO
            IssueDtoReq dto = IssueDtoReq.builder()
                    .title(title)
                    .description(description)
                    .category(IssueEntity.IssueCategory.valueOf(category.toUpperCase()))
                    .latitude(latitude)
                    .longitude(longitude)
                    .address(address)
                    .imagePaths(imagePaths)
                    .build();

            IssueDtoRes response = issueService.createIssue(dto, userEmail);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error uploading images: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error creating issue: " + e.getMessage());
        }
    }

    // ✅ Get issue by ID
    @GetMapping("/{id}")
    public ResponseEntity<IssueDtoRes> getIssueById(
            @PathVariable Long id,
            @RequestParam(value = "lat", required = false) Double latitude,
            @RequestParam(value = "lon", required = false) Double longitude) {

        try {
            IssueDtoRes issue = issueService.getIssueById(id, latitude, longitude);
            return ResponseEntity.ok(issue);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    // ✅ Get nearby issues (within radius)
    @GetMapping("/nearby")
    public ResponseEntity<List<IssueDtoRes>> getNearbyIssues(
            @RequestParam("lat") Double latitude,
            @RequestParam("lon") Double longitude,
            @RequestParam(value = "radius", required = false) Double radiusKm,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "category", required = false) String category) {

        try {
            List<IssueDtoRes> issues;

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

            if (statusEnum != null || categoryEnum != null) {
                issues = issueService.getNearbyIssuesWithFilters(
                        latitude, longitude, radiusKm, statusEnum, categoryEnum);
            } else {
                issues = issueService.getNearbyIssues(latitude, longitude, radiusKm);
            }

            return ResponseEntity.ok(issues);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    // ✅ Get all issues (with optional filters)
    @GetMapping
    public ResponseEntity<List<IssueDtoRes>> getAllIssues(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "category", required = false) String category) {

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

    // ✅ Get user's own issues
    @GetMapping("/my-issues")
    public ResponseEntity<List<IssueDtoRes>> getMyIssues() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            String userEmail = auth.getName();
            List<IssueDtoRes> issues = issueService.getUserIssues(userEmail);
            return ResponseEntity.ok(issues);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    // ✅ Delete issue (owner or admin only)
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteIssue(@PathVariable Long id) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
            }

            issueService.deleteIssue(id);
            return ResponseEntity.ok("Issue deleted successfully");
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }
}

