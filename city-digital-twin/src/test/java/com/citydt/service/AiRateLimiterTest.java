package com.citydt.service;

import com.citydt.config.AiProperties;
import com.citydt.exception.TooManyRequestsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiRateLimiterTest {

    private AiProperties props;
    private AiRateLimiter limiter;

    @BeforeEach
    void setUp() {
        props = new AiProperties();
        props.setRateLimitPerMinute(3);
        props.setGuestRateLimitPerMinute(2);
        props.setImageRateLimitPerMinute(2);
        props.setRateLimitCooldownSeconds(60);
        limiter = new AiRateLimiter(props);
    }

    @Test
    void guestChatUsesStricterLimit() {
        assertDoesNotThrow(() -> limiter.checkAndConsumeChat("ip:1.1.1.1", false));
        assertDoesNotThrow(() -> limiter.checkAndConsumeChat("ip:1.1.1.1", false));
        assertThrows(TooManyRequestsException.class,
                () -> limiter.checkAndConsumeChat("ip:1.1.1.1", false));
    }

    @Test
    void authenticatedChatAllowsMore() {
        assertDoesNotThrow(() -> limiter.checkAndConsumeChat("user:9", true));
        assertDoesNotThrow(() -> limiter.checkAndConsumeChat("user:9", true));
        assertDoesNotThrow(() -> limiter.checkAndConsumeChat("user:9", true));
        assertThrows(TooManyRequestsException.class,
                () -> limiter.checkAndConsumeChat("user:9", true));
    }

    @Test
    void imageLimitIsIndependent() {
        assertDoesNotThrow(() -> limiter.checkAndConsumeImage("user:1"));
        assertDoesNotThrow(() -> limiter.checkAndConsumeImage("user:1"));
        assertThrows(TooManyRequestsException.class,
                () -> limiter.checkAndConsumeImage("user:1"));
        // 对话配额不受影响
        assertDoesNotThrow(() -> limiter.checkAndConsumeChat("user:1", true));
    }

    @Test
    void internalCallerBypassesLimit() {
        for (int i = 0; i < 10; i++) {
            assertDoesNotThrow(() -> limiter.checkAndConsumeChat("internal:feedback", false));
        }
    }
}
