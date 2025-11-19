package com.civicissue.Entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "issues")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class IssueEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private IssueCategory category;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private IssueStatus status = IssueStatus.RECEIVED;

    @Column
    private Integer priority; // Calculated based on votes and comments

    @Column
    private String address; // Human-readable address

    @ElementCollection
    @CollectionTable(name = "issue_images", joinColumns = @JoinColumn(name = "issue_id"))
    @Column(name = "image_path")
    @Builder.Default
    private List<String> images = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_by", nullable = false)
    private UserEntity reportedBy;

    @Column(name = "assigned_to")
    private String assignedTo; // Email of assigned municipal staff

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Relationships
    @OneToMany(mappedBy = "issue", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CommentEntity> comments = new ArrayList<>();

    @OneToMany(mappedBy = "issue", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<VoteEntity> votes = new ArrayList<>();

    // Enum for Issue Categories
    public enum IssueCategory {
        POTHOLES,
        STREETLIGHT_FAILURE,
        GARBAGE_DISPOSAL,
        WATER_LEAKAGE,
        NOISE_POLLUTION,
        ROAD_DAMAGE,
        DRAINAGE_ISSUE,
        OTHER
    }

    // Enum for Issue Status
    public enum IssueStatus {
        RECEIVED,
        IN_PROGRESS,
        RESOLVED,
        CLOSED
    }
}

