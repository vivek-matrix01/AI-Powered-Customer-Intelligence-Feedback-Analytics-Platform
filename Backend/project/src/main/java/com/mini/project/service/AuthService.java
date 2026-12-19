package com.mini.project.service;

import com.mini.project.component.JwtComponent;
import com.mini.project.dto.AuthResponse;
import com.mini.project.dto.LoginRequest;
import com.mini.project.entity.User;
import com.mini.project.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String DEMO_EMAIL = "demo@nexus.local";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtComponent jwtComponent;

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        if (!user.isEmailVerified()) {
            throw new IllegalStateException("Verify your email before signing in");
        }

        return responseFor(user, false);
    }

    @Transactional
    public AuthResponse createDemoSession() {
        User demo = userRepository.findByEmailIgnoreCase(DEMO_EMAIL).orElseGet(() -> {
            byte[] password = new byte[32];
            new SecureRandom().nextBytes(password);
            User user = new User();
            user.setName("Demo workspace");
            user.setEmail(DEMO_EMAIL);
            user.setPassword(passwordEncoder.encode(Base64.getEncoder().encodeToString(password)));
            user.setRole("DEMO");
            user.setEmailVerified(true);
            return userRepository.save(user);
        });
        return responseFor(demo, true);
    }

    private AuthResponse responseFor(User user, boolean demo) {
        return new AuthResponse(
                jwtComponent.generateToken(user.getEmail()),
                user.getId(),
                user.getEmail(),
                user.getName(),
                user.getRole(),
                demo
        );
    }
}
