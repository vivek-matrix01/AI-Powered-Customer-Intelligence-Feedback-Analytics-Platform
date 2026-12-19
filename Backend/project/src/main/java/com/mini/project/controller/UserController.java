package com.mini.project.controller;

import com.mini.project.dto.MessageResponse;
import com.mini.project.dto.RegistrationRequest;
import com.mini.project.dto.UserProfileResponse;
import com.mini.project.entity.User;
import com.mini.project.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageResponse register(@Valid @RequestBody RegistrationRequest request) {
        userService.register(request);
        return new MessageResponse("Account created. Check your inbox to verify your email.");
    }

    @GetMapping("/me")
    public UserProfileResponse me(Authentication authentication) {
        return UserProfileResponse.from((User) authentication.getPrincipal());
    }
}
