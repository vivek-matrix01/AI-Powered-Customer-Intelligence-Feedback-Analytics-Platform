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

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtComponent jwtComponent;
    private final DemoSeedService demoSeedService;

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if ("DEMO".equals(user.getRole()) || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        if (!user.isEmailVerified()) {
            throw new IllegalStateException("Verify your email before signing in");
        }

        return responseFor(user, false);
    }

    @Transactional
    public AuthResponse createDemoSession() {
        User demo = new User();
        demo.setName("Demo workspace");
        demo.setEmail("demo-" + UUID.randomUUID() + "@nexus.local");
        demo.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        demo.setRole("DEMO");
        demo.setEmailVerified(true);
        userRepository.save(demo);
        demoSeedService.seed(demo);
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
