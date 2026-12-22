package com.coffeeshop.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.coffeeshop.backend.service.SecurityAuditService;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SecurityRateLimitFilter extends OncePerRequestFilter {
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final SecurityAuditService audit;

    public SecurityRateLimitFilter(SecurityAuditService audit) { this.audit = audit; }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(request.getMethod()) && isLimited(request.getRequestURI())) {
            cleanupExpired();
            String key = request.getRemoteAddr() + ":" + request.getRequestURI();
            Limit limit = limit(request.getRequestURI());
            Window window = windows.compute(key, (k,v) -> {
                long now = Instant.now().toEpochMilli();
                if (v == null || now - v.start >= limit.windowMillis) return new Window(now, 1);
                v.count++;
                return v;
            });
            if (window.count > limit.count) {
                audit.record(null, "RATE_LIMIT", "URI=" + request.getRequestURI());
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"status\":429,\"message\":\"Too many requests\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private void cleanupExpired() {
        long now = Instant.now().toEpochMilli();
        windows.entrySet().removeIf(entry -> now - entry.getValue().start >= 3_600_000);
        if (windows.size() > 10_000) {
            windows.keySet().stream().limit(windows.size() - 10_000).toList().forEach(windows::remove);
        }
    }

    private boolean isLimited(String uri) {
        return uri.equals("/api/auth/login") || uri.equals("/api/auth/forgot-password")
                || uri.equals("/api/auth/reset-password")
                || uri.equals("/api/me/email/change/request")
                || uri.equals("/api/me/email/change/confirm") || uri.contains("/vouchers");
    }

    private Limit limit(String uri) {
        if (uri.equals("/api/auth/login")) return new Limit(10, 60_000);
        if (uri.equals("/api/auth/forgot-password")) return new Limit(5, 3_600_000);
        if (uri.equals("/api/auth/reset-password")) return new Limit(10, 900_000);
        if (uri.equals("/api/me/email/change/request")) return new Limit(5, 3_600_000);
        if (uri.equals("/api/me/email/change/confirm")) return new Limit(10, 900_000);
        return new Limit(30, 60_000);
    }

    private record Limit(int count, long windowMillis) {}
    private static class Window {
        final long start; int count;
        Window(long start, int count) { this.start=start; this.count=count; }
    }
}
