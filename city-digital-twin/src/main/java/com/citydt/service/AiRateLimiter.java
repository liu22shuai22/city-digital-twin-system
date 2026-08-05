package com.citydt.service;

import com.citydt.config.AiProperties;
import com.citydt.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 按客户端标识的滑动窗口限流（进程内，单机有效）。
 * 已登录用户按 userId，未登录按 IP；文生图使用独立配额键。
 */
@Component
public class AiRateLimiter {

    private final AiProperties aiProperties;
    private final ConcurrentHashMap<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public AiRateLimiter(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
    }

    /** 对话限流：按是否登录选用不同配额 */
    public void checkAndConsumeChat(String clientKey, boolean authenticated) {
        int limit = authenticated
                ? aiProperties.getRateLimitPerMinute()
                : aiProperties.getGuestRateLimitPerMinute();
        checkAndConsume(clientKey, limit, "AI 请求过于频繁，请 "
                + aiProperties.getRateLimitCooldownSeconds() + " 秒后再试");
    }

    /** 文生图独立限流 */
    public void checkAndConsumeImage(String clientKey) {
        checkAndConsume(
                "img:" + (clientKey == null ? "guest" : clientKey),
                aiProperties.getImageRateLimitPerMinute(),
                "图片生成过于频繁，请 "
                        + aiProperties.getRateLimitCooldownSeconds() + " 秒后再试");
    }

    public void checkAndConsume(String clientKey) {
        checkAndConsumeChat(clientKey, true);
    }

    void checkAndConsume(String clientKey, int limit, String message) {
        if (limit <= 0) {
            return;
        }
        if (clientKey == null || clientKey.isBlank() || clientKey.startsWith("internal:")) {
            return;
        }

        long now = System.currentTimeMillis();
        long windowStart = now - 60_000L;
        Deque<Long> deque = windows.computeIfAbsent(clientKey, id -> new ArrayDeque<>());

        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst() < windowStart) {
                deque.pollFirst();
            }
            if (deque.size() >= limit) {
                throw new TooManyRequestsException(message);
            }
            deque.addLast(now);
        }
    }
}
