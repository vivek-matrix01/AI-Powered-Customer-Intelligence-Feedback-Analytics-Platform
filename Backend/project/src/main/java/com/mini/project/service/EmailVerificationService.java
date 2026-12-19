package com.mini.project.service;

import com.mini.project.entity.EmailVerificationToken;
import com.mini.project.entity.User;
import com.mini.project.repository.EmailVerificationTokenRepository;
import com.mini.project.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    @Value("${spring.mail.username:}")
    private String mailFrom;

    @Transactional
    public void issueVerification(User user) {
        tokenRepository.deleteByUser(user);

        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        EmailVerificationToken token = new EmailVerificationToken(
                null,
                hash(rawToken),
                user,
                Instant.now().plus(Duration.ofHours(24)),
                null
        );
        tokenRepository.save(token);

        String verificationUrl = frontendUrl + "/?verify=" + rawToken;
        if (mailFrom == null || mailFrom.isBlank()) {
            log.warn("Email delivery is not configured. Development verification link: {}", verificationUrl);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(user.getEmail());
        message.setSubject("Verify your Nexus account");
        message.setText("Hi " + user.getName() + ",\n\nVerify your email within 24 hours:\n" + verificationUrl
                + "\n\nIf you did not create this account, you can ignore this email.");
        mailSender.send(message);
    }

    @Transactional
    public void verify(String rawToken) {
        EmailVerificationToken token = tokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new IllegalArgumentException("Verification link is invalid"));

        if (token.getUsedAt() != null) {
            throw new IllegalStateException("Email has already been verified");
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalStateException("Verification link has expired");
        }

        User user = token.getUser();
        user.setEmailVerified(true);
        token.setUsedAt(Instant.now());
        userRepository.save(user);
        tokenRepository.save(token);
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
