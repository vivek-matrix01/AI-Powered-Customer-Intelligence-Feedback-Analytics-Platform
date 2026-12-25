package com.mini.project.service;

import com.mini.project.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final JdbcTemplate jdbc;

    public Map<String, Object> forProduct(Long productId, User actor) {
        boolean demo = "DEMO".equalsIgnoreCase(actor.getRole());
        String scope = demo ? " AND r.user_id = ?" : " AND u.role <> 'DEMO'";
        Object[] parameters = demo ? new Object[]{productId, actor.getId()} : new Object[]{productId};
        String base = " FROM review r JOIN users u ON u.id=r.user_id WHERE r.product_id=?" + scope
                + " AND (r.processing_status IS NULL OR r.processing_status='COMPLETED')";
        Map<String, Object> analytics = new LinkedHashMap<>();
        analytics.put("sentiment", jdbc.queryForList(
                "SELECT LOWER(TRIM(r.sentiment)) sentiment, COUNT(*) count" + base
                        + " AND LOWER(TRIM(r.sentiment)) IN ('positive','negative','neutral') GROUP BY LOWER(TRIM(r.sentiment))",
                parameters));
        analytics.put("severity", jdbc.queryForList(
                "SELECT LOWER(TRIM(r.severity)) severity, COUNT(*) count" + base
                        + " AND LOWER(TRIM(r.severity)) IN ('high','medium','low') GROUP BY LOWER(TRIM(r.severity))",
                parameters));
        String joinScope = " JOIN review r ON r.id=x.review_id JOIN users u ON u.id=r.user_id WHERE r.product_id=?" + scope
                + " AND (r.processing_status IS NULL OR r.processing_status='COMPLETED')";
        analytics.put("categories", jdbc.queryForList(
                "SELECT LOWER(TRIM(x.category_name)) category_name, COUNT(*) count FROM review_category x" + joinScope
                        + " GROUP BY LOWER(TRIM(x.category_name)) ORDER BY count DESC", parameters));
        analytics.put("keywords", jdbc.queryForList(
                "SELECT LOWER(TRIM(x.keyword)) keyword, COUNT(*) count FROM review_keyword x" + joinScope
                        + " GROUP BY LOWER(TRIM(x.keyword)) ORDER BY count DESC LIMIT 10", parameters));
        return analytics;
    }

    public Map<String, Object> assistantContext(Long productId, User actor) {
        Map<String, Object> analytics = forProduct(productId, actor);
        var categories = analytics.get("categories");
        Set<String> allowed = Set.of("product_quality", "refund", "delivery", "service", "safety", "packaging", "pricing", "other");
        List<?> safeCategories = categories instanceof List<?> list ? list.stream()
                .filter(row -> row instanceof Map<?, ?> map && allowed.contains(map.get("category_name"))).toList() : List.of();
        return Map.of("productId", productId, "sentiment", analytics.get("sentiment"),
                "severity", analytics.get("severity"), "categories", safeCategories);
    }
}
