package com.citydt.service;

import com.citydt.config.AiProperties;
import com.citydt.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 按用户 ID 的滑动窗口限流（进程内，单机有效）。
 */
@Component
public class AiRateLimiter {

    private final AiProperties aiProperties;
    private final ConcurrentHashMap<Long, Deque<Long>> windows = new ConcurrentHashMap<>();

    public AiRateLimiter(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
    }

    public void checkAndConsume(Long userId) {
        int limit = aiProperties.getRateLimitPerMinute();
        if (limit <= 0 || userId == null) {
            return;
        }

        long now = System.currentTimeMillis();
        long windowStart = now - 60_000L;
        Deque<Long> deque = windows.computeIfAbsent(userId, id -> new ArrayDeque<>());

        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < windowStart) {
                deque.pollFirst();
            }
            if (deque.size() >= limit) {
                throw new TooManyRequestsException(
                        "AI 请求过于频繁，请 " + aiProperties.getRateLimitCooldownSeconds() + " 秒后再试");
            }
            deque.addLast(now);
        }
    }
}
