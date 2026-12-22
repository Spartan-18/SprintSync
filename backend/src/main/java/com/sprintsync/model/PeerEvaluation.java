package com.sprintsync.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "peer_evaluations", uniqueConstraints = @UniqueConstraint(
        name = "uk_peer_evaluation_sprint_rater_ratee", columnNames = {"sprint_id", "rater_id", "ratee_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PeerEvaluation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sprint_id", nullable = false)
    private Sprint sprint;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rater_id", nullable = false)
    private User rater;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ratee_id", nullable = false)
    private User ratee;

    @Column(nullable = false) private int effort;
    @Column(nullable = false) private int quality;
    @Column(nullable = false) private int communication;
    @Column(nullable = false) private int reliability;
    @Column(length = 500) private String comment;
    @Column(nullable = false, updatable = false) private LocalDateTime createdAt;
    @Column(nullable = false) private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() { createdAt = updatedAt = LocalDateTime.now(); }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }
}
