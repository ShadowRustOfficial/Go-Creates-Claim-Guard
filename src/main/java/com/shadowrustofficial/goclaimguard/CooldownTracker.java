package com.shadowrustofficial.goclaimguard;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CooldownTracker {
    private final Map<String, Long> lastAlert = new ConcurrentHashMap<>();

    public boolean shouldSend(ClaimAlert alert, long nowMillis, int cooldownSeconds) {
        if (cooldownSeconds <= 0) return true;
        String key = alert.ownerId() + ":" + alert.attackerId();
        long interval = cooldownSeconds * 1000L;
        AtomicBoolean allowed = new AtomicBoolean(false);
        lastAlert.compute(key, (ignored, previous) -> {
            if (previous == null || nowMillis - previous >= interval) {
                allowed.set(true);
                return nowMillis;
            }
            return previous;
        });
        if (lastAlert.size() > 10_000) {
            long cutoff = nowMillis - Math.max(interval * 4, 300_000L);
            lastAlert.entrySet().removeIf(entry -> entry.getValue() < cutoff);
        }
        return allowed.get();
    }

    public void clear() {
        lastAlert.clear();
    }
}
