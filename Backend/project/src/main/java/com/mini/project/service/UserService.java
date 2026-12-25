package com.mini.project.service;

import com.mini.project.dto.RegistrationRequest;
import com.mini.project.entity.User;
import com.mini.project.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;

    @Transactional
    public void register(RegistrationRequest request) {
        String email = request.email().trim().toLowerCase();
        if (email.endsWith("@nexus.local")) {
            throw new IllegalArgumentException("This email domain is reserved");
        }
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalArgumentException("An account with this email already exists");
        }

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole("USER");
        user.setEmailVerified(false);
        userRepository.save(user);
        emailVerificationService.issueVerification(user);
    }
}
