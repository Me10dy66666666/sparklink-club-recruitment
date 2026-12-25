package com.sparklink.recruit.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
    private static final Set<String> STATIC_PATHS = Set.of(
            "/", "/index.html", "/app.js", "/styles.css", "/error.css", "/favicon.svg", "/robots.txt");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (STATIC_PATHS.contains(path) || path.startsWith("/assets/")) {
            filterChain.doFilter(request, response);
            return;
        }
        boolean apiRequest = path.startsWith("/api/") || path.equals("/health");
        String traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MDC.put("traceId", traceId);
        response.setHeader("X-Trace-Id", traceId);
        long startedAt = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000L;
            if (apiRequest && !path.equals("/health")) {
                log.info("{} {} -> {} ({} ms)", request.getMethod(), path, response.getStatus(), elapsedMillis);
            } else if (apiRequest) {
                log.debug("{} {} -> {} ({} ms)", request.getMethod(), path, response.getStatus(), elapsedMillis);
            }
            MDC.remove("traceId");
        }
    }
}
