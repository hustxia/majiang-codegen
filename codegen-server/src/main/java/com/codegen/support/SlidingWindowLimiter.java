package com.codegen.support;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 轻量滑动窗口计数器：单实例限流，超限不进线程池 */
public class SlidingWindowLimiter {

    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    /** @return true=允许；false=超限 */
    public boolean tryAcquire(String key, int max, long windowMs) {
        long now = Instant.now().toEpochMilli();
        Deque<Long> q = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() >= windowMs) {
                q.pollFirst();
            }
            if (q.size() >= max) {
                return false;
            }
            q.addLast(now);
            return true;
        }
    }

    public int used(String key, long windowMs) {
        long now = Instant.now().toEpochMilli();
        Deque<Long> q = windows.get(key);
        if (q == null) {
            return 0;
        }
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() >= windowMs) {
                q.pollFirst();
            }
            return q.size();
        }
    }

    public void clear() {
        windows.clear();
    }
}
