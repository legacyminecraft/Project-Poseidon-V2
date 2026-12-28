package com.legacyminecraft.poseidon.world.chunk;

import net.minecraft.server.RegionFileCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ChunkStorageTest {

    private static final Runnable NO_CHECK = () -> {};

    @TempDir
    private File directory;
    private ChunkSystem system;
    private ChunkStorage storage;

    @AfterEach
    void tearDown() {
        this.system.runIo(RegionFileCache::a);
        this.system.shutdown();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void readsWrittenChunks(boolean enabled) throws IOException {
        create(enabled);
        byte[][] data = new byte[40][];
        for (int i = 0; i < data.length; i++) {
            data[i] = randomData(i);
            this.storage.write(i - 20, -i, data[i], NO_CHECK);
        }
        for (int i = 0; i < data.length; i++) {
            assertThat(read(i - 20, -i)).isEqualTo(data[i]);
        }

        this.storage.flush();
        assertThat(this.storage.getPendingWriteCount()).isZero();
        assertThat(this.storage.takeSizeDelta()).isPositive();
        for (int i = 0; i < data.length; i++) {
            assertThat(read(i - 20, -i)).isEqualTo(data[i]);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void checksExistenceWithoutCreatingRegionFiles(boolean enabled) {
        create(enabled);
        assertThat(this.storage.exists(3, 4)).isFalse();
        assertThat(new File(this.directory, "region")).doesNotExist();

        this.storage.write(3, 4, randomData(1), NO_CHECK);
        assertThat(this.storage.exists(3, 4)).isTrue();
        this.storage.flush();
        assertThat(this.storage.exists(3, 4)).isTrue();
        assertThat(this.storage.exists(4, 3)).isFalse();
    }

    @Test
    void pendingWritesAreVisibleAndReplacedByNewerOnes() throws IOException {
        create(true);
        CountDownLatch gate = new CountDownLatch(1);
        AtomicInteger writes = new AtomicInteger();
        this.system.getIo().submit(new PrioritizedTask(() -> awaitUninterruptibly(gate)), ChunkPriority.BLOCKING);

        byte[] latest = randomData(3);
        this.storage.write(0, 0, randomData(1), writes::incrementAndGet);
        this.storage.write(0, 0, randomData(2), writes::incrementAndGet);
        this.storage.write(0, 0, latest, writes::incrementAndGet);
        assertThat(this.storage.getPendingWriteCount()).isOne();
        assertThat(read(0, 0)).isEqualTo(latest);

        gate.countDown();
        this.storage.flush();
        assertThat(writes).hasValue(1);
        assertThat(read(0, 0)).isEqualTo(latest);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void failedWriteDoesNotBlockFlush(boolean enabled) {
        create(enabled);
        this.storage.write(0, 0, randomData(1), () -> {
            throw new IllegalStateException("expected");
        });
        this.storage.flush();
        assertThat(this.storage.exists(0, 0)).isFalse();
    }

    private void create(boolean enabled) {
        this.system = new ChunkSystem(enabled, 3);
        this.storage = new ChunkStorage(this.system, this.directory);
    }

    private byte[] read(int x, int z) throws IOException {
        try (DataInputStream input = this.storage.read(x, z)) {
            return input.readAllBytes();
        }
    }

    private static byte[] randomData(int seed) {
        byte[] data = new byte[20_000];
        new Random(seed).nextBytes(data);
        return data;
    }

    private static void awaitUninterruptibly(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
