package com.legacyminecraft.poseidon.world.chunk;

import org.jspecify.annotations.Nullable;

/**
 * An operation that consists of several stages, each of which may run on a
 * different executor. Changing the priority or cancelling the operation
 * affects its current and all following stages.
 */
abstract class StagedTask {

    private ChunkPriority priority;
    private boolean cancelled = false;
    private @Nullable PrioritizedTask stage;
    private @Nullable PrioritizedExecutor stageExecutor;

    StagedTask(ChunkPriority priority) {
        this.priority = priority;
    }

    final void schedule(PrioritizedExecutor executor, Runnable action) {
        PrioritizedTask task = new PrioritizedTask(action);
        ChunkPriority currentPriority;
        synchronized (this) {
            if (this.cancelled) {
                return;
            }
            this.stage = task;
            this.stageExecutor = executor;
            currentPriority = this.priority;
        }
        executor.submit(task, currentPriority);
    }

    public final void raisePriority(ChunkPriority newPriority) {
        PrioritizedTask task;
        PrioritizedExecutor executor;
        synchronized (this) {
            if (!newPriority.isHigherThan(this.priority)) {
                return;
            }
            this.priority = newPriority;
            task = this.stage;
            executor = this.stageExecutor;
        }
        if (task != null && executor != null && !task.isClaimed()) {
            executor.submit(task, newPriority);
        }
    }

    public final synchronized void cancel() {
        this.cancelled = true;
        if (this.stage != null) {
            this.stage.cancel();
        }
    }
}
