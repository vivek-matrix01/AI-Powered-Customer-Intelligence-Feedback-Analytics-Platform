package com.mini.project.component;

import com.mini.project.entity.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {
    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final AtomicLong lastCleanup = new AtomicLong();
    private static final int MAX_BUCKETS = 10_000;
    private static final long IDLE_NANOS = TimeUnit.MINUTES.toNanos(10);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!"POST".equals(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        String path = request.getServletPath();
        String ip = request.getRemoteAddr();
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        User user = authentication != null && authentication.getPrincipal() instanceof User u ? u : null;
        boolean allowed = switch (path) {
            case "/auth/login" -> take("login:" + ip, 5);
            case "/user/register" -> take("register:" + ip, 3);
            case "/auth/demo" -> take("demo:" + ip, 5);
            case "/reviews" -> user == null || take("review:" + user.getId(), 10)
                    && (!"DEMO".equals(user.getRole()) || take("demo-ai:" + ip, 25));
            case "/admin/chat" -> user == null || take("chat:" + user.getId(), 5)
                    && (!"DEMO".equals(user.getRole()) || take("demo-ai:" + ip, 25));
            default -> true;
        };
        if (!allowed) {
            log.warn("Rate limit exceeded for route {}", path);
            response.setStatus(429);
            response.setContentType("application/json");
            response.setHeader("Retry-After", "60");
            response.getWriter().write("{\"error\":\"Too many requests. Please try again in a minute.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean take(String key, int capacity) {
        long now = System.nanoTime();
        long last = lastCleanup.get();
        if (now - last > TimeUnit.MINUTES.toNanos(1) && lastCleanup.compareAndSet(last, now)) {
            buckets.entrySet().removeIf(entry -> now - entry.getValue().lastAccess > IDLE_NANOS);
        }
        TokenBucket bucket = buckets.get(key);
        if (bucket == null) {
            if (buckets.size() >= MAX_BUCKETS) return false;
            bucket = buckets.computeIfAbsent(key, ignored -> new TokenBucket(capacity, now));
        }
        return bucket.tryConsume(now);
    }

    static final class TokenBucket {
        private final int capacity;
        private double tokens;
        private volatile long lastAccess;

        TokenBucket(int capacity, long now) {
            this.capacity = capacity;
            this.tokens = capacity;
            this.lastAccess = now;
        }

        synchronized boolean tryConsume(long now) {
            double refill = (now - lastAccess) * (double) capacity / TimeUnit.MINUTES.toNanos(1);
            tokens = Math.min(capacity, tokens + Math.max(0, refill));
            lastAccess = Math.max(lastAccess, now);
            if (tokens < 1) return false;
            tokens -= 1;
            return true;
        }
    }
}
