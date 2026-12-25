package com.mini.project.controller;

import com.mini.project.dto.AuthResponse;
import com.mini.project.dto.LoginRequest;
import com.mini.project.dto.MessageResponse;
import com.mini.project.service.AuthService;
import com.mini.project.service.EmailVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final EmailVerificationService emailVerificationService;

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/demo")
    public AuthResponse demo() {
        return authService.createDemoSession();
    }

    @GetMapping("/verify-email")
    public ResponseEntity<MessageResponse> verifyEmail(@RequestParam String token) {
        emailVerificationService.verify(token);
        return ResponseEntity.ok(new MessageResponse("Email verified. You can now sign in."));
    }
}
