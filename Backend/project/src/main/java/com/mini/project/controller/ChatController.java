package com.mini.project.controller;

import com.mini.project.dto.ChatRequest;
import com.mini.project.entity.User;
import com.mini.project.service.AnalyticsService;
import com.mini.project.service.AiServiceClient;
import com.mini.project.service.PrivacyRedactor;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/admin/chat")
@RequiredArgsConstructor
public class ChatController {
    private final AiServiceClient aiService;
    private final AnalyticsService analytics;
    private final PrivacyRedactor redactor;

    @Value("${ai.service.chat-url:http://localhost:8000/chat}")
    private String aiChatUrl;

    @PostMapping
    public ResponseEntity<?> chatWithAi(@Valid @RequestBody ChatRequest request, Authentication authentication) {
        User actor = (User) authentication.getPrincipal();
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("message", redactor.redact(request.message()));
        if (request.productId() != null) {
            payload.put("product_context", analytics.assistantContext(request.productId(), actor));
        }
        try {
            Map<?, ?> response = aiService.post(aiChatUrl, payload, Map.class);
            return ResponseEntity.ok(response);
        } catch (Exception error) {
            log.warn("Assistant request failed ({})", error.getClass().getSimpleName());
            return ResponseEntity.status(503).body(Map.of("error", "The AI assistant is temporarily unavailable."));
        }
    }
}
