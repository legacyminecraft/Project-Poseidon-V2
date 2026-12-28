package com.legacyminecraft.poseidon.world.chunk;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class PrioritizedExecutorTest {

    private final PrioritizedExecutor executor = new PrioritizedExecutor("Test", 1);
    private final CountDownLatch gate = new CountDownLatch(1);
    private final List<String> order = Collections.synchronizedList(new ArrayList<>());

    @AfterEach
    void tearDown() {
        this.executor.shutdown();
    }

    @Test
    void runsByPriorityThenSubmissionOrder() throws InterruptedException {
        block();
        submit("normal 1", ChunkPriority.NORMAL);
        submit("normal 2", ChunkPriority.NORMAL);
        submit("high", ChunkPriority.HIGH);
        submit("blocking", ChunkPriority.BLOCKING);
        release();

        assertThat(this.order).containsExactly("blocking", "high", "normal 1", "normal 2");
    }

    @Test
    void runsResubmittedTaskOnceWithHigherPriority() throws InterruptedException {
        block();
        submit("first", ChunkPriority.NORMAL);
        PrioritizedTask raised = submit("raised", ChunkPriority.NORMAL);
        this.executor.submit(raised, ChunkPriority.BLOCKING);
        release();

        assertThat(this.order).containsExactly("raised", "first");
    }

    @Test
    void doesNotRunCancelledTask() throws InterruptedException {
        block();
        assertThat(submit("cancelled", ChunkPriority.NORMAL).cancel()).isTrue();
        release();

        assertThat(this.order).isEmpty();
    }

    @Test
    void survivesFailingTask() throws InterruptedException {
        this.executor.submit(new PrioritizedTask(() -> {
            throw new IllegalStateException("expected");
        }), ChunkPriority.NORMAL);
        submit("next", ChunkPriority.NORMAL);
        release();

        assertThat(this.order).containsExactly("next");
    }

    @Test
    void withoutThreadsRunsImmediately() {
        Thread[] thread = new Thread[1];
        new PrioritizedExecutor("Inline", 0)
                .submit(new PrioritizedTask(() -> thread[0] = Thread.currentThread()), ChunkPriority.NORMAL);

        assertThat(thread[0]).isSameAs(Thread.currentThread());
    }

    private void block() throws InterruptedException {
        CountDownLatch started = new CountDownLatch(1);
        this.executor.submit(new PrioritizedTask(() -> {
            started.countDown();
            try {
                this.gate.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }), ChunkPriority.BLOCKING);
        assertThat(started.await(5, TimeUnit.SECONDS)).isTrue();
    }

    private PrioritizedTask submit(String name, ChunkPriority priority) {
        PrioritizedTask task = new PrioritizedTask(() -> this.order.add(name));
        this.executor.submit(task, priority);
        return task;
    }

    private void release() throws InterruptedException {
        CountDownLatch finished = new CountDownLatch(1);
        this.executor.submit(new PrioritizedTask(finished::countDown), ChunkPriority.NORMAL);
        this.gate.countDown();
        assertThat(finished.await(5, TimeUnit.SECONDS)).isTrue();
    }
}
