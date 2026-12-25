package com.mini.project.service;

import com.mini.project.entity.SupportTicket;
import com.mini.project.entity.TicketEvent;
import com.mini.project.repository.SupportTicketRepository;
import com.mini.project.repository.TicketEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketServiceTest {
    @Test
    void overdueOpenTicketEscalatesOnce() {
        var repository = mock(SupportTicketRepository.class);
        var events = mock(TicketEventRepository.class);
        var publisher = mock(ApplicationEventPublisher.class);
        var ticketService = new TicketService(repository, events, publisher);
        SupportTicket ticket = new SupportTicket();
        ticket.setId(42L);
        ticket.setStatus(SupportTicket.Status.OPEN);
        ticket.setDueAt(Instant.now().minusSeconds(60));
        when(repository.lockById(42L)).thenReturn(Optional.of(ticket));

        ticketService.escalate(42L);
        assertNotNull(ticket.getEscalatedAt());
        assertEquals(SupportTicket.Status.OPEN, ticket.getStatus());

        ticketService.escalate(42L);
        verify(events, times(1)).save(any(TicketEvent.class));
        verifyNoInteractions(publisher);
    }
}
