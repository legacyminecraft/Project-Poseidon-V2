package com.legacyminecraft.poseidon.command;

import java.util.HashMap;
import java.util.Map;

// Util class for live plugin reload confirmation
public final class ConfirmationTracker {
    private record Progress(long lastRun, int count) {
    }

    private final Map<String, Progress> pending = new HashMap<>();
    private final long windowMillis;
    private final int requiredRuns;

    public ConfirmationTracker(long windowMillis, int requiredRuns) {
        if (requiredRuns < 1) {
            throw new IllegalArgumentException("requiredRuns must be at least 1");
        }
        this.windowMillis = windowMillis;
        this.requiredRuns = requiredRuns;
    }

    public synchronized int run(String key) {
        long now = System.currentTimeMillis();
        pending.values().removeIf(progress -> now - progress.lastRun() > windowMillis);

        Progress previous = pending.get(key);
        int count = (previous == null ? 0 : previous.count()) + 1;

        if (count >= requiredRuns) {
            pending.remove(key);
            return 0;
        }

        pending.put(key, new Progress(now, count));
        return requiredRuns - count;
    }

    public long windowSeconds() {
        return windowMillis / 1000;
    }
}
