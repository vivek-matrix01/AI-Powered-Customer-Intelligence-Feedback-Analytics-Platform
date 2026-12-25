package com.mini.project.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewWorker {
    private final ReviewProcessingService processing;
    private final ComplaintRules rules;
    private final PrivacyRedactor redactor;
    private final AiServiceClient aiService;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${ai.service.url}")
    private String aiServiceUrl;

    @Scheduled(fixedDelayString = "${app.review.poll-ms:1000}")
    public void processNext() {
        var job = processing.claimNext();
        if (job == null) return;
        try {
            if (rules.suspicious(job.text())) {
                log.warn("Suspicious instructions detected in review {}", job.id());
                processing.complete(job, null, rules.manual(job.text(), "Suspicious instructions detected; human review required."));
                return;
            }
            if (rules.safetySignal(job.text())) {
                processing.complete(job, null, rules.manual(job.text(), "Reported safety concern needs immediate human triage."));
                return;
            }
            String redacted = redactor.redact(job.text());
            if (redacted.length() > 5500) {
                processing.complete(job, null, rules.manual(job.text(), "Redacted complaint exceeds the analysis limit."));
                return;
            }
            String response = aiService.post(aiServiceUrl, Map.of("review", redacted), String.class);
            var analysis = rules.validate(mapper.readTree(response), redacted);
            var decision = rules.evaluate(analysis, job.text());
            processing.complete(job, analysis, decision);
            log.info("Review {} analysis completed", job.id());
        } catch (Exception error) {
            log.warn("Review {} attempt {} failed ({})", job.id(), job.attempt(), error.getClass().getSimpleName());
            processing.retry(job);
        }
    }
}
