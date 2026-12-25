package com.mini.project.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Getter
@Setter
@Table(name = "support_ticket", indexes = @Index(name = "idx_ticket_sla", columnList = "status,due_at"))
public class SupportTicket {
    public enum Priority { P1, P2, P3 }
    public enum Status { OPEN, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false, unique = true)
    private Review review;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;
    @Column(nullable = false, length = 400)
    private String reason;
    @Column(nullable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant dueAt;
    private Instant firstResponseAt;
    private Instant escalatedAt;
    private Instant updatedAt;
    private Long assigneeId;
    private String assigneeName;
    @Column(columnDefinition = "TEXT")
    private String resolutionNote;

    @Version
    private Long version;

    public String getCode() {
        return "NX-" + id;
    }
}
