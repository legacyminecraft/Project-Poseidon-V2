package com.legacyminecraft.poseidon.world.chunk;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

/**
 * Provides the threads that chunks are loaded, generated and saved on.
 * <p>
 * If the chunk system is disabled, there are no such threads and all work is
 * done by the thread that requests it.
 */
public final class ChunkSystem {

    private final boolean enabled;
    private final PrioritizedExecutor workers;
    private final PrioritizedExecutor io;

    public ChunkSystem(boolean enabled, int workerThreads) {
        this.enabled = enabled;
        int threads = workerThreads > 0
                ? workerThreads
                : Math.clamp(Runtime.getRuntime().availableProcessors() / 2, 1, 4);
        this.workers = new PrioritizedExecutor("Poseidon Chunk Worker", enabled ? threads : 0);
        this.io = new PrioritizedExecutor("Poseidon Chunk I/O", enabled ? 1 : 0);
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    PrioritizedExecutor getWorkers() {
        return this.workers;
    }

    PrioritizedExecutor getIo() {
        return this.io;
    }

    /**
     * Runs an action on the I/O thread, which is the only thread that may
     * access region files, and waits for its result.
     */
    public <T> T callIo(Supplier<T> action) {
        if (this.io.isExecutorThread()) {
            return action.get();
        }

        CompletableFuture<T> future = new CompletableFuture<>();
        this.io.submit(new PrioritizedTask(() -> {
            try {
                future.complete(action.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        }), ChunkPriority.BLOCKING);

        try {
            return future.join();
        } catch (CompletionException e) {
            throw unwrap(e);
        }
    }

    public void runIo(Runnable action) {
        callIo(() -> {
            action.run();
            return true;
        });
    }

    /**
     * Stops all threads. Tasks that are still queued are discarded, so pending
     * writes must be flushed first.
     */
    public void shutdown() {
        this.workers.shutdown();
        this.io.shutdown();
    }

    static RuntimeException unwrap(CompletionException e) {
        if (e.getCause() instanceof Error error) {
            throw error;
        }
        return e.getCause() instanceof RuntimeException cause ? cause : e;
    }
}
