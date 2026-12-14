package com.example.demo.ai;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Simple fixed-window per-client limiter; the endpoint is public and each call costs a Gemini request. */
@Component
public class RateLimiter {
    static final int LIMIT = 20;
    private static final long WINDOW_SECONDS = 60;

    private record Window(long start, int count) {}
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public boolean tryAcquire(String key) {
        long now = Instant.now().getEpochSecond();
        if (windows.size() > 50_000) windows.clear();
        boolean[] ok = {true};
        windows.compute(key, (k, w) -> {
            if (w == null || now - w.start() >= WINDOW_SECONDS) return new Window(now, 1);
            if (w.count() >= LIMIT) { ok[0] = false; return w; }
            return new Window(w.start(), w.count() + 1);
        });
        return ok[0];
    }
}
