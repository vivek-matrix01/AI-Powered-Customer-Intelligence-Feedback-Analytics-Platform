package com.mini.project.service;

import com.mini.project.entity.SupportTicket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class TicketNotification {
    public record Event(String recipient, String ticketCode, SupportTicket.Status status, boolean created) { }

    private final JavaMailSender sender;
    @Value("${spring.mail.username:}")
    private String senderAddress;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(Event event) {
        if (senderAddress == null || senderAddress.isBlank()) return;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(senderAddress);
            message.setTo(event.recipient());
            message.setSubject("Nexus Voice ticket " + event.ticketCode());
            message.setText(event.created()
                    ? "Your complaint has been received. Track " + event.ticketCode() + " in your Nexus Voice account."
                    : "Your ticket " + event.ticketCode() + " is now " + event.status().name().replace('_', ' ').toLowerCase()
                        + ". Sign in to view the update.");
            sender.send(message);
            log.info("Ticket notification sent for {}", event.ticketCode());
        } catch (Exception error) {
            log.warn("Ticket notification failed for {} ({})", event.ticketCode(), error.getClass().getSimpleName());
        }
    }
}
