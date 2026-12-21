package com.sprintsync.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "github_activity",
        uniqueConstraints = @UniqueConstraint(columnNames = {"team_id", "ref"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GithubActivity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id")
    private Team team;

    /** Matched SprintSync user, or null if the GitHub login is not linked to a member. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    private String authorLogin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActivityType type;

    /** Commit SHA, or "pr-<number>" for pull requests. */
    @Column(nullable = false)
    private String ref;

    @Column(length = 1000)
    private String message;

    private LocalDateTime activityDate;
}
