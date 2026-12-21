package com.chikitsaspace.aiservice.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class AiRateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MILLIS = Duration.ofMinutes(1).toMillis();
    private final int requestsPerMinute;
    private final Cache<String, RequestWindow> windows = Caffeine.newBuilder()
            .maximumSize(20_000)
            .expireAfterAccess(Duration.ofMinutes(2))
            .build();

    public AiRateLimitFilter(@Value("${app.rate-limit.requests-per-minute:30}") int requestsPerMinute) {
        if (requestsPerMinute < 1) {
            throw new IllegalArgumentException("AI rate limit must be at least one request per minute");
        }
        this.requestsPerMinute = requestsPerMinute;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                || path.startsWith("/actuator/")
                || path.startsWith("/swagger-ui/")
                || path.startsWith("/v3/api-docs")
                || "/error".equals(path);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String key = authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName())
                ? authentication.getName()
                : request.getRemoteAddr();
        RequestWindow window = windows.get(key, ignored -> new RequestWindow(System.currentTimeMillis()));
        if (!window.tryAcquire(System.currentTimeMillis(), requestsPerMinute)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"rate_limit_exceeded\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    static final class RequestWindow {
        private long startedAt;
        private int requestCount;

        RequestWindow(long now) {
            this.startedAt = now;
        }

        synchronized boolean tryAcquire(long now, int limit) {
            if (now - startedAt >= WINDOW_MILLIS || now < startedAt) {
                startedAt = now;
                requestCount = 0;
            }
            if (requestCount >= limit) {
                return false;
            }
            requestCount++;
            return true;
        }
    }
}
