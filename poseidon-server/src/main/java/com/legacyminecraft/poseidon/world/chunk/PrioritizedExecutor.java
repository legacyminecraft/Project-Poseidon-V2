package com.legacyminecraft.poseidon.world.chunk;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs tasks ordered by priority, and by submission order within the same
 * priority.
 * <p>
 * An executor without threads runs every task immediately on the thread that
 * submits it.
 */
final class PrioritizedExecutor {

    private static final Logger log = LoggerFactory.getLogger(PrioritizedExecutor.class);

    private final PriorityBlockingQueue<Entry> queue = new PriorityBlockingQueue<>();
    private final AtomicLong sequence = new AtomicLong();
    private final List<Thread> threads = new ArrayList<>();
    private volatile boolean running;

    PrioritizedExecutor(String name, int threadCount) {
        this.running = threadCount > 0;
        for (int i = 1; i <= threadCount; i++) {
            Thread thread = new Thread(this::runTasks, threadCount == 1 ? name : name + " #" + i);
            thread.setDaemon(true);
            this.threads.add(thread);
            thread.start();
        }
    }

    /**
     * Queues a task. An unclaimed task may be submitted again to raise its
     * priority.
     */
    void submit(PrioritizedTask task, ChunkPriority priority) {
        if (!this.running) {
            runTask(task);
            return;
        }

        this.queue.add(new Entry(task, priority, this.sequence.getAndIncrement()));
        if (!this.running) {
            // The executor was shut down meanwhile, so no thread may be left to pick this up
            runTask(task);
        }
    }

    boolean isExecutorThread() {
        return this.threads.contains(Thread.currentThread());
    }

    void shutdown() {
        this.running = false;
        this.threads.forEach(Thread::interrupt);
    }

    private void runTasks() {
        while (this.running) {
            try {
                runTask(this.queue.take().task());
            } catch (InterruptedException e) {
                // Only used to wake the thread up on shutdown
            }
        }
    }

    private static void runTask(PrioritizedTask task) {
        try {
            task.run();
        } catch (Throwable t) {
            log.error("Error executing chunk task", t);
        }
    }

    private record Entry(PrioritizedTask task, ChunkPriority priority, long sequence) implements Comparable<Entry> {

        @Override
        public int compareTo(Entry other) {
            int result = this.priority.compareTo(other.priority);
            return result != 0 ? result : Long.compare(this.sequence, other.sequence);
        }
    }
}
