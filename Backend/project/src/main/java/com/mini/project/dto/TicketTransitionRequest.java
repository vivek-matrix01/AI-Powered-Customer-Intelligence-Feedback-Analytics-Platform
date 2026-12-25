package com.mini.project.dto;

import com.mini.project.entity.SupportTicket;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TicketTransitionRequest(
        @NotNull SupportTicket.Status status,
        @Size(max = 1000) String note
) { }
