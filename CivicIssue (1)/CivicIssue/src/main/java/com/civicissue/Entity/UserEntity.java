package com.civicissue.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;


@Entity
@Table(name = "users")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@ToString(exclude = {"issues", "comments", "votes", "notifications"}) // Exclude relationships to avoid circular references
@Builder
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(unique = true, nullable = false)
    private String email;

    //@Size(min = 10, max = 10)
    //@Pattern(regexp = "^[0-9]{10}$")
    //@Column(length = 10)
    private String phoneNo;

    @Column(length = 255)
    private String address;

    @Column(nullable = false)
    private String password;

    private String profile;

    @Column(nullable = true)
    private Double latitude;

    @Column(nullable = true)
    private Double longitude;

    @Column(name = "is_email_verified")
    @Builder.Default
    private boolean isEmailVerify = false;

    @Column(nullable = false)
    @Builder.Default
    private String role = "USER";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    // Account Status Enum
    public enum AccountStatus {
        PENDING,    // Waiting for admin approval
        ACTIVE,     // Account is active
        PAUSED,     // Temporarily suspended by admin
        REJECTED    // Registration rejected by admin
    }

    // Relationships
    @OneToMany(mappedBy = "reportedBy", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<IssueEntity> issues = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CommentEntity> comments = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<VoteEntity> votes = new ArrayList<>();

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<NotificationEntity> notifications = new ArrayList<>();
}
