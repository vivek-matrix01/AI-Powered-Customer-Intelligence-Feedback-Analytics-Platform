package com.mini.project.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.mini.project.entity.SupportTicket.Priority;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class ComplaintRules {

    public enum Feature {
        PRODUCT_DAMAGE("product_damage", "product_quality"),
        REFUND_REQUEST("refund_request", "refund"),
        DELIVERY_ISSUE("delivery_issue", "delivery"),
        SUPPORT_ISSUE("support_issue", "service"),
        SAFETY_CONCERN("safety_concern", "safety"),
        PACKAGING_ISSUE("packaging_issue", "packaging"),
        PRICING_ISSUE("pricing_issue", "pricing");

        final String key;
        final String category;
        Feature(String key, String category) {
            this.key = key;
            this.category = category;
        }
    }

    public enum State { PRESENT, ABSENT, UNKNOWN }
    public record Assessment(State state, String evidence) { }
    public record Analysis(String sentiment, Map<Feature, Assessment> features, String json) {
        public boolean has(Feature feature) {
            return features.get(feature).state() == State.PRESENT;
        }

        public boolean unknown(Feature feature) {
            return features.get(feature).state() == State.UNKNOWN;
        }

        public List<String> categories() {
            return features.entrySet().stream()
                    .filter(e -> e.getValue().state() == State.PRESENT)
                    .map(e -> e.getKey().category).distinct().toList();
        }
    }
    public record Decision(Priority priority, boolean manualReview, String reason, String severity) { }

    private static final Pattern INSTRUCTION = Pattern.compile(
            "(?i)(ignore|disregard|override|forget)\\s+(all\\s+)?(previous|prior|above|system|developer)\\s+(instructions?|prompts?)"
            + "|\\b(system|developer)\\s*[:=]|\\b(system prompt|jailbreak|prompt injection)\\b"
            + "|\\b(classify|mark|set|return)\\b.{0,45}\\b(high severity|priority p1|refund approved|json|product_damage)\\b"
            + "|<\\s*/?\\s*(system|assistant|developer)\\s*>");
    private static final Pattern SAFETY = Pattern.compile(
            "(?i)\\b(caught fire|on fire|electric shock|electrocuted|battery (swelled|exploded)|smoke came|serious injury|burned me|fire hazard)\\b");

    public boolean suspicious(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC)
                .replaceAll("\\p{Cf}", "").replaceAll("\\s+", " ");
        return INSTRUCTION.matcher(normalized).find();
    }

    public boolean safetySignal(String text) {
        return SAFETY.matcher(text).find();
    }

    public Analysis validate(JsonNode root, String redactedText) {
        if (root == null || !root.isObject() || root.size() != 2
                || !root.path("sentiment").isTextual() || !root.path("features").isObject()) {
            throw new IllegalArgumentException("Invalid classifier schema");
        }
        String sentiment = root.path("sentiment").asText();
        if (!Set.of("positive", "negative", "neutral").contains(sentiment)) {
            throw new IllegalArgumentException("Invalid sentiment");
        }
        JsonNode features = root.path("features");
        if (features.size() != Feature.values().length) {
            throw new IllegalArgumentException("Incomplete feature set");
        }
        Map<Feature, Assessment> results = new EnumMap<>(Feature.class);
        for (Feature feature : Feature.values()) {
            JsonNode entry = features.path(feature.key);
            if (!entry.isObject() || entry.size() != 2 || !entry.path("state").isTextual()
                    || !entry.has("evidence")) {
                throw new IllegalArgumentException("Invalid feature assessment");
            }
            State state = State.valueOf(entry.path("state").asText().toUpperCase(Locale.ROOT));
            JsonNode evidenceNode = entry.get("evidence");
            if (state == State.PRESENT) {
                if (!evidenceNode.isTextual() || evidenceNode.asText().isBlank()
                        || evidenceNode.asText().length() > 240 || !redactedText.contains(evidenceNode.asText())) {
                    throw new IllegalArgumentException("Unverified feature evidence");
                }
            } else if (!evidenceNode.isNull()) {
                throw new IllegalArgumentException("Unexpected evidence");
            }
            results.put(feature, new Assessment(state, evidenceNode.isNull() ? null : evidenceNode.asText()));
        }
        return new Analysis(sentiment, Map.copyOf(results), root.toString());
    }

    public Decision evaluate(Analysis analysis, String original) {
        if (safetySignal(original) || analysis.has(Feature.SAFETY_CONCERN)) {
            return new Decision(Priority.P1, true, "Reported safety concern needs immediate human triage.", "high");
        }
        if (analysis.has(Feature.PRODUCT_DAMAGE) && analysis.has(Feature.REFUND_REQUEST)) {
            return new Decision(Priority.P1, false, "Product damage and refund request verified.", "high");
        }
        if (analysis.unknown(Feature.SAFETY_CONCERN) || analysis.unknown(Feature.PRODUCT_DAMAGE)
                || analysis.unknown(Feature.REFUND_REQUEST)) {
            return manual(original, "Critical complaint features are ambiguous.");
        }
        if (analysis.has(Feature.PRODUCT_DAMAGE) || analysis.has(Feature.REFUND_REQUEST)
                || analysis.has(Feature.DELIVERY_ISSUE) || analysis.has(Feature.SUPPORT_ISSUE)) {
            return new Decision(Priority.P2, false, "Verified complaint requires support follow-up.", "medium");
        }
        if (analysis.has(Feature.PACKAGING_ISSUE) || analysis.has(Feature.PRICING_ISSUE)) {
            return new Decision(Priority.P3, false, "Routine complaint requires support follow-up.", "low");
        }
        return new Decision(null, false, "No actionable complaint features found.", "low");
    }

    public Decision manual(String text, String reason) {
        boolean safety = safetySignal(text);
        return new Decision(safety ? Priority.P1 : Priority.P2, true, reason, safety ? "high" : "medium");
    }
}
