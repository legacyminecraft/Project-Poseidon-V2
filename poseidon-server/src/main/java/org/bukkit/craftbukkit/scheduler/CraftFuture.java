package org.bukkit.craftbukkit.scheduler;

import org.jspecify.annotations.Nullable;

import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class CraftFuture<T> implements Runnable, Future<T> {

    private final CraftScheduler craftScheduler;
    private final Callable<T> callable;
    private final ObjectContainer<T> returnStore = new ObjectContainer<>();
    private boolean done = false;
    private boolean running = false;
    private boolean cancelled = false;
    private @Nullable Exception e = null;
    private int taskId = -1;

    CraftFuture(CraftScheduler craftScheduler, Callable<T> callable) {
        this.callable = callable;
        this.craftScheduler = craftScheduler;
    }

    public void run() {
        synchronized (this) {
            if (this.cancelled) {
                return;
            }
            this.running = true;
        }
        try {
            this.returnStore.setObject(this.callable.call());
        } catch (Exception e) {
            this.e = e;
        }
        synchronized (this) {
            this.running = false;
            this.done = true;
            this.notify();
        }
    }

    public T get() throws InterruptedException, ExecutionException {
        try {
            return get(0L, TimeUnit.MILLISECONDS);
        } catch (TimeoutException te) {}
        return null;
    }

    public T get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        synchronized (this) {
            if (isDone()) {
                return getResult();
            }
            this.wait(TimeUnit.MILLISECONDS.convert(timeout, unit));
            return getResult();
        }
    }

    public T getResult() throws ExecutionException {
        if (this.cancelled) {
            throw new CancellationException();
        }
        if (this.e != null) {
            throw new ExecutionException(this.e);
        }
        return this.returnStore.getObject();
    }

    public boolean isDone() {
        synchronized (this) {
            return this.done;
        }
    }

    public boolean isCancelled() {
        synchronized (this) {
            return this.cancelled;
        }
    }

    public boolean cancel(boolean mayInterruptIfRunning) {
        synchronized (this) {
            if (this.cancelled) {
                return false;
            }
            this.cancelled = true;
            if (this.taskId != -1) {
                this.craftScheduler.cancelTask(this.taskId);
            }
            return !this.running && !this.done;
        }
    }

    public void setTaskId(int taskId) {
        synchronized (this) {
            this.taskId = taskId;
        }
    }
}
