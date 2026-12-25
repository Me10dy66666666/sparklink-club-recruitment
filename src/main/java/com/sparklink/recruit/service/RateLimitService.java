package com.sparklink.recruit.service;

import com.sparklink.recruit.config.AppProperties;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * 轻量会话级滑动窗口限流器，用于保护 /api/ai/ask 不被频繁调用。
 */
@Service
public class RateLimitService {

    private static final long WINDOW_MILLIS = 60_000L;
    private static final int CLEANUP_THRESHOLD = 2_000;

    private final AppProperties properties;
    private final Clock clock;
    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public RateLimitService(AppProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public boolean tryAcquire(String key) {
        int limit = properties.getAi().getRateLimitPerMinute();
        if (limit <= 0) {
            return true;
        }
        long now = clock.millis();
        Deque<Long> window = windows.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        synchronized (window) {
            evictExpired(window, now);
            if (window.size() >= limit) {
                return false;
            }
            window.addLast(now);
        }
        if (windows.size() > CLEANUP_THRESHOLD) {
            cleanup(now);
        }
        return true;
    }

    private void evictExpired(Deque<Long> window, long now) {
        while (!window.isEmpty() && now - window.peekFirst() >= WINDOW_MILLIS) {
            window.pollFirst();
        }
    }

    private void cleanup(long now) {
        windows.entrySet().removeIf(entry -> {
            Deque<Long> window = entry.getValue();
            synchronized (window) {
                evictExpired(window, now);
                return window.isEmpty();
            }
        });
    }
}
