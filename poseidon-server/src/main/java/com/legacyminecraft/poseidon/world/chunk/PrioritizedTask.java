package com.legacyminecraft.poseidon.world.chunk;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A runnable that is executed at most once, even if it is queued repeatedly.
 */
final class PrioritizedTask {

    private final Runnable action;
    private final AtomicBoolean claimed = new AtomicBoolean();

    PrioritizedTask(Runnable action) {
        this.action = action;
    }

    void run() {
        if (this.claimed.compareAndSet(false, true)) {
            this.action.run();
        }
    }

    boolean isClaimed() {
        return this.claimed.get();
    }

    boolean cancel() {
        return this.claimed.compareAndSet(false, true);
    }
}
