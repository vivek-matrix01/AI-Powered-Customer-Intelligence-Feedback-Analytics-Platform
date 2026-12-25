package com.mini.project.controller;

import com.mini.project.dto.TicketTransitionRequest;
import com.mini.project.dto.TicketView;
import com.mini.project.entity.User;
import com.mini.project.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {
    private final TicketService ticketService;

    @GetMapping
    public List<TicketView> list(Authentication authentication) {
        return ticketService.list((User) authentication.getPrincipal());
    }

    @GetMapping("/{id}")
    public TicketView details(@PathVariable Long id, Authentication authentication) {
        return ticketService.details(id, (User) authentication.getPrincipal());
    }

    @PostMapping("/{id}/transition")
    public TicketView transition(@PathVariable Long id, @Valid @RequestBody TicketTransitionRequest request,
                                 Authentication authentication) {
        return ticketService.transition(id, (User) authentication.getPrincipal(), request);
    }
}
