package com.legacyminecraft.poseidon.world.chunk;

import com.legacyminecraft.poseidon.util.ChunkPos;
import net.minecraft.server.RegionFileCache;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.DeflaterOutputStream;

/**
 * Reads and writes the serialized chunks of a world.
 * <p>
 * Chunks that have been saved but not written yet are kept in memory, so a
 * read always returns the data that was saved last.
 */
public final class ChunkStorage {

    private static final Logger log = LoggerFactory.getLogger(ChunkStorage.class);

    private final ChunkSystem chunkSystem;
    private final File directory;
    private final Map<Long, PendingWrite> pendingWrites = new ConcurrentHashMap<>();
    private final AtomicLong sizeDelta = new AtomicLong();
    private final Object flushLock = new Object();

    public ChunkStorage(ChunkSystem chunkSystem, File directory) {
        this.chunkSystem = chunkSystem;
        this.directory = directory;
    }

    ChunkSystem getChunkSystem() {
        return this.chunkSystem;
    }

    /**
     * Gets the uncompressed data of a chunk that has not been written yet.
     */
    byte @Nullable [] getPendingData(int x, int z) {
        PendingWrite write = this.pendingWrites.get(ChunkPos.of(x, z));
        return write != null ? write.data : null;
    }

    public int getPendingWriteCount() {
        return this.pendingWrites.size();
    }

    /**
     * Reads a chunk from its region file. Must be called on the I/O thread.
     */
    @Nullable DataInputStream readFromDisk(int x, int z) {
        return RegionFileCache.c(this.directory, x, z);
    }

    /**
     * Reads a chunk, waiting for the I/O thread if necessary.
     *
     * @return the uncompressed data, or {@code null} if the chunk does not
     *     exist
     */
    public @Nullable DataInputStream read(int x, int z) {
        byte[] pending = getPendingData(x, z);
        if (pending != null) {
            return new DataInputStream(new ByteArrayInputStream(pending));
        }
        return this.chunkSystem.callIo(() -> readFromDisk(x, z));
    }

    public boolean exists(int x, int z) {
        return this.pendingWrites.containsKey(ChunkPos.of(x, z))
                || this.chunkSystem.callIo(() -> RegionFileCache.hasChunk(this.directory, x, z));
    }

    /**
     * Saves a chunk. If an older version of it has not been written yet, only
     * the new version is written.
     *
     * @param x the X coordinate of the chunk
     * @param z the Z coordinate of the chunk
     * @param data the uncompressed data, which must not be modified afterwards
     * @param sessionCheck run before writing, throws an exception if writing
     *     is not allowed
     */
    public void write(int x, int z, byte[] data, Runnable sessionCheck) {
        PendingWrite write = new PendingWrite(x, z, data, sessionCheck);
        this.pendingWrites.put(write.key, write);
        write.schedule(this.chunkSystem.getWorkers(), write::compress);
    }

    /**
     * Gets by how many bytes the region files have grown since this method was
     * last called.
     */
    public long takeSizeDelta() {
        return this.sizeDelta.getAndSet(0L);
    }

    /**
     * Waits until all chunks that have been saved are written.
     */
    public void flush() {
        this.pendingWrites.values().forEach(write -> write.raisePriority(ChunkPriority.BLOCKING));

        boolean interrupted = false;
        synchronized (this.flushLock) {
            while (!this.pendingWrites.isEmpty()) {
                try {
                    this.flushLock.wait();
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private final class PendingWrite extends StagedTask {

        private final int x;
        private final int z;
        private final long key;
        private final byte[] data;
        private final Runnable sessionCheck;

        private PendingWrite(int x, int z, byte[] data, Runnable sessionCheck) {
            super(ChunkPriority.NORMAL);
            this.x = x;
            this.z = z;
            this.key = ChunkPos.of(x, z);
            this.data = data;
            this.sessionCheck = sessionCheck;
        }

        private void compress() {
            if (isSuperseded()) {
                return;
            }

            try {
                ByteArrayOutputStream output = new ByteArrayOutputStream(8096);
                try (DeflaterOutputStream deflater = new DeflaterOutputStream(output)) {
                    deflater.write(this.data);
                }
                byte[] compressed = output.toByteArray();
                schedule(ChunkStorage.this.chunkSystem.getIo(), () -> writeToDisk(compressed));
            } catch (Throwable t) {
                fail(t);
            }
        }

        private void writeToDisk(byte[] compressed) {
            if (isSuperseded()) {
                return;
            }

            try {
                this.sessionCheck.run();
                RegionFileCache.write(ChunkStorage.this.directory, this.x, this.z, compressed);
                ChunkStorage.this.sizeDelta.addAndGet(RegionFileCache.b(ChunkStorage.this.directory, this.x, this.z));
                finish();
            } catch (Throwable t) {
                fail(t);
            }
        }

        private boolean isSuperseded() {
            return ChunkStorage.this.pendingWrites.get(this.key) != this;
        }

        private void fail(Throwable t) {
            log.error("Failed to save chunk ({}, {}) in {}", this.x, this.z, ChunkStorage.this.directory, t);
            finish();
        }

        private void finish() {
            ChunkStorage.this.pendingWrites.remove(this.key, this);
            synchronized (ChunkStorage.this.flushLock) {
                ChunkStorage.this.flushLock.notifyAll();
            }
        }
    }
}
