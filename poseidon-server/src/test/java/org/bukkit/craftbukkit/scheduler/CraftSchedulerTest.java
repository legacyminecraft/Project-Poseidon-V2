package org.bukkit.craftbukkit.scheduler;

import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CraftSchedulerTest {

    private CraftScheduler scheduler;
    private Plugin plugin;

    @BeforeEach
    void setUp() {
        this.scheduler = new CraftScheduler();
        this.plugin = mockPlugin("TestPlugin");
    }

    private static Plugin mockPlugin(String name) {
        Plugin plugin = mock(Plugin.class);
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getLogger()).thenReturn(Logger.getLogger(name));
        when(plugin.getDescription()).thenReturn(new PluginDescriptionFile(name, "1.0", "test.Main"));
        return plugin;
    }

    private void tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.scheduler.mainThreadHeartbeat();
        }
    }

    @Test
    void delayedTaskRunsAfterDelay() {
        AtomicInteger runs = new AtomicInteger();
        this.scheduler.runTaskLater(this.plugin, runs::incrementAndGet, 3L);

        tick(2);
        assertThat(runs).hasValue(0);
        tick(1);
        assertThat(runs).hasValue(1);
        tick(10);
        assertThat(runs).hasValue(1);
    }

    @Test
    void repeatingTaskRunsUntilCancelled() {
        AtomicInteger runs = new AtomicInteger();
        BukkitTask task = this.scheduler.runTaskTimer(this.plugin, runs::incrementAndGet, 0L, 2L);

        tick(5);
        assertThat(runs).hasValue(3);
        assertThat(this.scheduler.isQueued(task.getTaskId())).isTrue();

        this.scheduler.cancelTask(task.getTaskId());
        tick(10);
        assertThat(runs).hasValue(3);
        assertThat(task.isCancelled()).isTrue();
        assertThat(this.scheduler.isQueued(task.getTaskId())).isFalse();
    }

    @Test
    void consumerTaskCanCancelItself() {
        AtomicInteger runs = new AtomicInteger();
        this.scheduler.runTaskTimer(this.plugin, task -> {
            if (runs.incrementAndGet() == 2) {
                this.scheduler.cancelTask(task.getTaskId());
            }
        }, 0L, 1L);

        tick(10);
        assertThat(runs).hasValue(2);
    }

    @Test
    void legacyMethodsReturnTaskIds() {
        AtomicInteger runs = new AtomicInteger();
        int id = this.scheduler.scheduleSyncRepeatingTask(this.plugin, runs::incrementAndGet, 1L, 1L);

        assertThat(id).isPositive();
        tick(3);
        assertThat(runs).hasValue(3);
        assertThat(this.scheduler.getPendingTasks()).extracting(BukkitTask::getTaskId).containsExactly(id);
    }

    @Test
    void cancelTasksOnlyCancelsTasksOfPlugin() {
        Plugin other = mockPlugin("OtherPlugin");
        AtomicInteger ownRuns = new AtomicInteger();
        AtomicInteger otherRuns = new AtomicInteger();
        this.scheduler.runTaskTimer(this.plugin, ownRuns::incrementAndGet, 1L, 1L);
        this.scheduler.runTaskTimer(other, otherRuns::incrementAndGet, 1L, 1L);

        this.scheduler.cancelTasks(this.plugin);
        tick(3);
        assertThat(ownRuns).hasValue(0);
        assertThat(otherRuns).hasValue(3);

        this.scheduler.cancelAllTasks();
        tick(3);
        assertThat(otherRuns).hasValue(3);
    }

    @Test
    void asyncTaskRunsOffMainThread() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        Thread mainThread = Thread.currentThread();
        AtomicInteger offMainThread = new AtomicInteger();
        this.scheduler.runTaskLaterAsynchronously(this.plugin, () -> {
            if (Thread.currentThread() != mainThread) {
                offMainThread.incrementAndGet();
            }
            latch.countDown();
        }, 2L);

        tick(3);
        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(offMainThread).hasValue(1);
    }

    @Test
    void syncMethodFutureCompletesOnHeartbeat() throws Exception {
        Future<String> future = this.scheduler.callSyncMethod(this.plugin, () -> "result");
        assertThat(future.isDone()).isFalse();

        tick(1);
        assertThat(future.isDone()).isTrue();
        assertThat(future.get()).isEqualTo("result");
    }

    @Test
    void disabledPluginCannotScheduleTasks() {
        when(this.plugin.isEnabled()).thenReturn(false);

        assertThatThrownBy(() -> this.scheduler.runTask(this.plugin, () -> {}))
                .isInstanceOf(IllegalPluginAccessException.class);
    }
}
