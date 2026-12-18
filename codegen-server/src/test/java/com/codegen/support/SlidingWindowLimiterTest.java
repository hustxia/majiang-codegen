package com.codegen.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlidingWindowLimiterTest {

    @Test
    void 窗口内超限被拒() {
        SlidingWindowLimiter limiter = new SlidingWindowLimiter();
        assertTrue(limiter.tryAcquire("u1", 3, 60_000));
        assertTrue(limiter.tryAcquire("u1", 3, 60_000));
        assertTrue(limiter.tryAcquire("u1", 3, 60_000));
        assertFalse(limiter.tryAcquire("u1", 3, 60_000));
        assertEquals(3, limiter.used("u1", 60_000));
    }

    @Test
    void 不同用户互不干扰() {
        SlidingWindowLimiter limiter = new SlidingWindowLimiter();
        limiter.tryAcquire("u1", 1, 60_000);
        assertFalse(limiter.tryAcquire("u1", 1, 60_000));
        assertTrue(limiter.tryAcquire("u2", 1, 60_000));
    }

    @Test
    void 窗口过期后自动放行() throws InterruptedException {
        SlidingWindowLimiter limiter = new SlidingWindowLimiter();
        assertTrue(limiter.tryAcquire("u1", 1, 60));
        assertFalse(limiter.tryAcquire("u1", 1, 60));
        Thread.sleep(80);
        assertTrue(limiter.tryAcquire("u1", 1, 60));
    }
}
