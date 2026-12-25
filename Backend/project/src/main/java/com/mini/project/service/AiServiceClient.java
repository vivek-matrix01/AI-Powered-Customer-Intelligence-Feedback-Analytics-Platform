package com.mini.project.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class AiServiceClient {
    private final RestTemplate restTemplate;

    @Value("${ai.service.token:}")
    private String token;

    public <T> T post(String url, Object body, Class<T> responseType) {
        HttpHeaders headers = new HttpHeaders();
        if (!token.isBlank()) headers.setBearerAuth(token);
        return restTemplate.postForObject(url, new HttpEntity<>(body, headers), responseType);
    }
}
