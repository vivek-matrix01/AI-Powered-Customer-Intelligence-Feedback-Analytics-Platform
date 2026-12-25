package com.mini.project.service;

import com.mini.project.entity.SupportTicket;
import com.mini.project.repository.SupportTicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class TicketEscalationWorker {
    private final SupportTicketRepository repository;
    private final TicketService tickets;

    @Scheduled(fixedDelayString = "${app.sla.poll-ms:30000}")
    public void escalateOverdue() {
        var due = repository.findOverdue(Instant.now(), SupportTicket.Status.OPEN, PageRequest.of(0, 100));
        for (Long id : due) tickets.escalate(id);
    }
}
