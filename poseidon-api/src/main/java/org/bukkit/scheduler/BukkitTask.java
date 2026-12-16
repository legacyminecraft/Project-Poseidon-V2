package org.bukkit.scheduler;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.plugin.Plugin;

/**
 * Represents a task being executed by the scheduler
 */

public interface BukkitTask {

    /**
     * Returns the taskId for the task
     *
     * @return Task id number
     */
    int getTaskId();

    /**
     * Returns the Plugin that owns this task
     *
     * @return The Plugin that owns the task
     */
    Plugin getOwner();

    /**
     * Returns true if the Task is a sync task
     *
     * @return true if the task is run by main thread
     */
    boolean isSync();

    // Poseidon start - backport modern scheduler API
    /**
     * Returns true if this task has been cancelled.
     *
     * @return true if the task has been cancelled
     */
    @PoseidonBackport
    boolean isCancelled();

    /**
     * Will attempt to cancel this task.
     */
    @PoseidonBackport
    void cancel();
    // Poseidon end
}
