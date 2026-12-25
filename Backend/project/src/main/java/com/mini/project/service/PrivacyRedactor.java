package com.mini.project.service;

import org.springframework.stereotype.Component;
import java.util.regex.Pattern;

@Component
public class PrivacyRedactor {
    private static final Pattern EMAIL = Pattern.compile("(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b");
    private static final Pattern CARD = Pattern.compile("(?<!\\d)(?:\\d[ -]?){13,19}(?!\\d)");
    private static final Pattern PHONE = Pattern.compile("(?<![\\w\\d])(?:\\+?\\d[ .()-]?){9,12}\\d(?![\\w\\d])");

    public String redact(String text) {
        String redacted = EMAIL.matcher(text).replaceAll("[EMAIL_REDACTED]");
        redacted = CARD.matcher(redacted).replaceAll("[NUMBER_REDACTED]");
        return PHONE.matcher(redacted).replaceAll("[PHONE_REDACTED]");
    }
}
