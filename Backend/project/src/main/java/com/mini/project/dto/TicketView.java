package com.mini.project.dto;

import com.mini.project.entity.SupportTicket;
import com.mini.project.entity.TicketEvent;
import java.time.Instant;
import java.util.List;

public record TicketView(Long id, String code, Long reviewId, Long productId, String customer,
                         String complaint, String verifiedFeatures, SupportTicket.Priority priority,
                         SupportTicket.Status status, String reason, Instant createdAt, Instant dueAt,
                         Instant firstResponseAt, Instant escalatedAt, String assignee, String resolutionNote,
                         List<EventView> history) {

    public static TicketView from(SupportTicket ticket, List<TicketEvent> events) {
        var review = ticket.getReview();
        return new TicketView(ticket.getId(), ticket.getCode(), review.getId(), review.getProductId(),
                review.getUser().getName(), review.getReviewText(), review.getAnalysisFeatures(),
                ticket.getPriority(), ticket.getStatus(), ticket.getReason(), ticket.getCreatedAt(),
                ticket.getDueAt(), ticket.getFirstResponseAt(), ticket.getEscalatedAt(),
                ticket.getAssigneeName(), ticket.getResolutionNote(),
                events.stream().map(EventView::from).toList());
    }

    public record EventView(String action, String actor, Instant occurredAt, String note) {
        public static EventView from(TicketEvent event) {
            return new EventView(event.getAction(), event.getActor(), event.getOccurredAt(), event.getNote());
        }
    }
}
