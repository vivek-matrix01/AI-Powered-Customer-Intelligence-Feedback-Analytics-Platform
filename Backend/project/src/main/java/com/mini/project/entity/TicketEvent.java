package com.mini.project.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Getter
@Setter
@Table(name = "ticket_event", indexes = @Index(name = "idx_ticket_event_time", columnList = "ticket_id,occurred_at"))
public class TicketEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;
    @Column(nullable = false)
    private String action;
    @Column(nullable = false)
    private String actor;
    @Column(nullable = false)
    private Instant occurredAt;
    @Column(length = 1000)
    private String note;
}
