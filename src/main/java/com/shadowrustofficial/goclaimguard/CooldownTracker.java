package com.shadowrustofficial.goclaimguard;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CooldownTracker {
    private final Map<String, Long> lastAlert = new ConcurrentHashMap<>();

    public boolean shouldSend(ClaimAlert alert, long nowMillis, int cooldownSeconds) {
        if (cooldownSeconds <= 0) return true;
        String key = alert.ownerId() + ":" + alert.attackerId();
        long interval = cooldownSeconds * 1000L;
        Long previous = lastAlert.put(key, nowMillis);
        if (previous == null || nowMillis - previous >= interval) return true;
        lastAlert.put(key, previous);
        return false;
    }

    public void clear() {
        lastAlert.clear();
    }
}
