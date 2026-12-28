package com.legacyminecraft.poseidon.world.chunk;

import org.bukkit.Chunk;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

/**
 * Loads or generates a single chunk up to the point where it has to be added
 * to the world by the main thread.
 */
public final class ChunkTask extends StagedTask {

    private static final Logger log = LoggerFactory.getLogger(ChunkTask.class);

    private final int x;
    private final int z;
    private final ChunkStorage storage;
    private final ChunkReader reader;
    private final @Nullable TerrainGenerator generator;
    private final Consumer<ChunkTask> completionListener;
    private final CompletableFuture<@Nullable PreparedChunk> result = new CompletableFuture<>();
    private volatile boolean generate;

    // Only accessed by the main thread
    private final List<Consumer<? super @Nullable Chunk>> callbacks = new ArrayList<>();
    private boolean requestedByPlayers = false;

    /**
     * Creates a new task.
     *
     * @param x the X coordinate of the chunk
     * @param z the Z coordinate of the chunk
     * @param generate whether to generate the chunk if it does not exist
     * @param priority the initial priority
     * @param storage the storage to read from
     * @param reader deserializes the chunk
     * @param generator generates the chunk, or {@code null} if this has to be
     *     done by the main thread
     * @param completionListener called on an arbitrary thread when the result
     *     is available
     */
    public ChunkTask(int x, int z, boolean generate, ChunkPriority priority, ChunkStorage storage, ChunkReader reader,
                     @Nullable TerrainGenerator generator, Consumer<ChunkTask> completionListener) {
        super(priority);
        this.x = x;
        this.z = z;
        this.generate = generate;
        this.storage = storage;
        this.reader = reader;
        this.generator = generator;
        this.completionListener = completionListener;
    }

    public void start() {
        ChunkSystem system = this.storage.getChunkSystem();
        byte[] pending = this.storage.getPendingData(this.x, this.z);
        if (pending != null) {
            schedule(system.getWorkers(), () -> prepare(new DataInputStream(new ByteArrayInputStream(pending))));
        } else {
            schedule(system.getIo(), () -> {
                DataInputStream input = null;
                try {
                    input = this.storage.readFromDisk(this.x, this.z);
                } catch (Throwable t) {
                    log.error("Failed to read chunk ({}, {})", this.x, this.z, t);
                }
                DataInputStream finalInput = input;
                schedule(system.getWorkers(), () -> prepare(finalInput));
            });
        }
    }

    private void prepare(@Nullable DataInputStream input) {
        try {
            PreparedChunk chunk = null;
            if (input != null) {
                try {
                    chunk = this.reader.read(this.x, this.z, input);
                } catch (Exception e) {
                    log.error("Failed to load chunk ({}, {})", this.x, this.z, e);
                }
            }
            if (chunk == null && this.generate && this.generator != null) {
                chunk = new PreparedChunk(this.generator.generate(this.x, this.z), null, true);
            }
            this.result.complete(chunk);
        } catch (Throwable t) {
            this.result.completeExceptionally(t);
        }
        this.completionListener.accept(this);
    }

    /**
     * Waits for the result.
     *
     * @return the chunk, or {@code null} if it does not exist and was not
     *     generated
     */
    public @Nullable PreparedChunk join() {
        try {
            return this.result.join();
        } catch (CompletionException e) {
            throw ChunkSystem.unwrap(e);
        }
    }

    public int getX() {
        return this.x;
    }

    public int getZ() {
        return this.z;
    }

    public boolean shouldGenerate() {
        return this.generate;
    }

    public void requestGeneration() {
        this.generate = true;
    }

    public void addCallback(Consumer<? super @Nullable Chunk> callback) {
        this.callbacks.add(callback);
    }

    public void setRequestedByPlayers(boolean requestedByPlayers) {
        this.requestedByPlayers = requestedByPlayers;
    }

    public boolean isNeeded() {
        return this.requestedByPlayers || !this.callbacks.isEmpty();
    }

    public void runCallbacks(@Nullable Chunk chunk) {
        for (Consumer<? super @Nullable Chunk> callback : this.callbacks) {
            runCallback(callback, chunk);
        }
        this.callbacks.clear();
    }

    public static void runCallback(Consumer<? super @Nullable Chunk> callback, @Nullable Chunk chunk) {
        try {
            callback.accept(chunk);
        } catch (Throwable t) {
            log.error("Error executing chunk load callback", t);
        }
    }

    @FunctionalInterface
    public interface ChunkReader {
        @Nullable PreparedChunk read(int x, int z, DataInputStream input) throws IOException;
    }

    @FunctionalInterface
    public interface TerrainGenerator {
        net.minecraft.server.Chunk generate(int x, int z);
    }
}
