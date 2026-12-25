package com.mini.project.controller;

import com.mini.project.entity.User;
import com.mini.project.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/analytics")
@RequiredArgsConstructor
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    @GetMapping("/{productId}")
    public Map<String, Object> getAnalytics(@PathVariable Long productId, Authentication authentication) {
        if (productId <= 0) throw new IllegalArgumentException("Product ID must be positive");
        return analyticsService.forProduct(productId, (User) authentication.getPrincipal());
    }
}
