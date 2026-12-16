package org.bukkit.craftbukkit.scheduler;

import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitWorker;

import java.util.concurrent.ThreadFactory;

public class CraftWorker implements Runnable, BukkitWorker {

    private static int hashIdCounter = 1;
    private static Object hashIdCounterSync = new Object();

    private final int hashId;

    private final Plugin owner;
    private final int taskId;

    private final Thread t;
    private final CraftThreadManager parent;

    private final Runnable task;

    private static final ThreadFactory factory = Thread.ofPlatform().name("CraftWorker-", 1).factory(); // Poseidon

    CraftWorker(CraftThreadManager parent, Runnable task, Plugin owner, int taskId) {
        this.parent = parent;
        this.taskId = taskId;
        this.task = task;
        this.owner = owner;
        this.hashId = CraftWorker.getNextHashId();
        this.t = factory.newThread(this); // Poseidon
        this.t.start();
    }

    public void run() {

        try {
            this.task.run();
        } catch (Exception e) {
            e.printStackTrace();
        }

        synchronized (this.parent.workers) {
            this.parent.workers.remove(this);
        }

    }

    public int getTaskId() {
        return this.taskId;
    }

    public Plugin getOwner() {
        return this.owner;
    }

    public Thread getThread() {
        return this.t;
    }

    public void interrupt() {
        this.t.interrupt();
    }

    public boolean isAlive() {
        return this.t.isAlive();
    }

    private static int getNextHashId() {
        synchronized (hashIdCounterSync) {
            return hashIdCounter++;
        }
    }

    @Override
    public int hashCode() {
        return this.hashId;
    }

    @Override
    public boolean equals(Object other) {
        if (other == null) {
            return false;
        }

        if (!(other instanceof CraftWorker otherCraftWorker)) {
            return false;
        }

        return otherCraftWorker.hashCode() == this.hashId;
    }

}
