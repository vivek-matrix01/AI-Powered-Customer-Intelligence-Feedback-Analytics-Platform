package com.mini.project.service;

import com.mini.project.dto.TicketTransitionRequest;
import com.mini.project.dto.TicketView;
import com.mini.project.entity.Review;
import com.mini.project.entity.SupportTicket;
import com.mini.project.entity.TicketEvent;
import com.mini.project.entity.User;
import com.mini.project.repository.SupportTicketRepository;
import com.mini.project.repository.TicketEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketService {

    private final SupportTicketRepository tickets;
    private final TicketEventRepository events;
    private final ApplicationEventPublisher publisher;

    @Value("${app.sla.p1-minutes:60}")
    private long p1Minutes;
    @Value("${app.sla.p2-minutes:240}")
    private long p2Minutes;
    @Value("${app.sla.p3-minutes:1440}")
    private long p3Minutes;

    @Transactional
    public void createForReview(Review review, ComplaintRules.Decision decision) {
        if (decision.priority() == null || review.getTicket() != null) return;
        Instant now = Instant.now();
        SupportTicket ticket = new SupportTicket();
        ticket.setReview(review);
        ticket.setPriority(decision.priority());
        ticket.setStatus(SupportTicket.Status.OPEN);
        ticket.setReason(decision.reason());
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        long minutes = switch (decision.priority()) {
            case P1 -> p1Minutes;
            case P2 -> p2Minutes;
            case P3 -> p3Minutes;
        };
        ticket.setDueAt(now.plus(Duration.ofMinutes(minutes)));
        tickets.save(ticket);
        review.setTicket(ticket);
        record(ticket, "CREATED", "System", decision.reason());
        notifyCustomer(ticket, true);
        log.info("Ticket {} created with priority {}", ticket.getCode(), ticket.getPriority());
    }

    @Transactional(readOnly = true)
    public List<TicketView> list(User actor) {
        var page = PageRequest.of(0, 100);
        var scoped = isAdmin(actor) ? tickets.findRealTickets(page) : tickets.findOwned(actor.getId(), page);
        return scoped.stream().map(ticket -> TicketView.from(ticket, List.of())).toList();
    }

    @Transactional(readOnly = true)
    public TicketView details(Long id, User actor) {
        SupportTicket ticket = tickets.findById(id).orElseThrow(TicketService::notFound);
        checkAccess(ticket, actor);
        return view(ticket);
    }

    @Transactional
    public TicketView transition(Long id, User actor, TicketTransitionRequest request) {
        if (!isAdmin(actor) && !isDemo(actor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Support privileges required");
        }
        SupportTicket ticket = tickets.lockById(id).orElseThrow(TicketService::notFound);
        checkAccess(ticket, actor);
        var previous = ticket.getStatus();
        if (previous == request.status()) return view(ticket);
        boolean allowed = switch (previous) {
            case OPEN -> request.status() == SupportTicket.Status.ASSIGNED;
            case ASSIGNED -> request.status() == SupportTicket.Status.IN_PROGRESS;
            case IN_PROGRESS -> request.status() == SupportTicket.Status.RESOLVED;
            case RESOLVED -> request.status() == SupportTicket.Status.CLOSED;
            case CLOSED -> false;
        };
        if (!allowed) throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid ticket status transition");
        String note = request.note() == null ? "" : request.note().trim();
        if (request.status() == SupportTicket.Status.RESOLVED && note.isBlank()) {
            throw new IllegalArgumentException("A resolution note is required");
        }
        Instant now = Instant.now();
        if (request.status() == SupportTicket.Status.ASSIGNED) {
            ticket.setAssigneeId(actor.getId());
            ticket.setAssigneeName(actor.getName());
            ticket.setFirstResponseAt(now);
        }
        if (request.status() == SupportTicket.Status.RESOLVED) ticket.setResolutionNote(note);
        ticket.setStatus(request.status());
        ticket.setUpdatedAt(now);
        record(ticket, request.status().name(), actor.getName(), note);
        notifyCustomer(ticket, false);
        return view(ticket);
    }

    @Transactional
    public void escalate(Long id) {
        SupportTicket ticket = tickets.lockById(id).orElse(null);
        if (ticket == null || ticket.getStatus() != SupportTicket.Status.OPEN
                || ticket.getEscalatedAt() != null || ticket.getDueAt().isAfter(Instant.now())) return;
        ticket.setEscalatedAt(Instant.now());
        ticket.setUpdatedAt(Instant.now());
        record(ticket, "ESCALATED", "System", "First-response target was missed; manager attention required.");
        log.warn("Ticket {} missed its first response SLA", ticket.getCode());
    }

    private TicketView view(SupportTicket ticket) {
        return TicketView.from(ticket, events.findByTicketIdOrderByOccurredAtAscIdAsc(ticket.getId()));
    }

    private void record(SupportTicket ticket, String action, String actor, String note) {
        TicketEvent event = new TicketEvent();
        event.setTicket(ticket);
        event.setAction(action);
        event.setActor(actor);
        event.setNote(note);
        event.setOccurredAt(Instant.now());
        events.save(event);
    }

    private void notifyCustomer(SupportTicket ticket, boolean created) {
        User customer = ticket.getReview().getUser();
        if (!isDemo(customer) && customer.isEmailVerified()) {
            publisher.publishEvent(new TicketNotification.Event(customer.getEmail(), ticket.getCode(), ticket.getStatus(), created));
        }
    }

    private void checkAccess(SupportTicket ticket, User actor) {
        User owner = ticket.getReview().getUser();
        if (Objects.equals(owner.getId(), actor.getId())) return;
        if (isAdmin(actor) && !isDemo(owner)) return;
        throw notFound();
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found");
    }

    private static boolean isAdmin(User user) {
        return "ADMIN".equalsIgnoreCase(user.getRole());
    }

    private static boolean isDemo(User user) {
        return "DEMO".equalsIgnoreCase(user.getRole());
    }
}
