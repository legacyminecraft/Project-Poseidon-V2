package com.legacyminecraft.poseidon.world.chunk;

import net.minecraft.server.Chunk;
import net.minecraft.server.NBTTagCompound;
import net.minecraft.server.RegionFileCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class ChunkTaskTest {

    @TempDir
    private File directory;
    private final ChunkSystem system = new ChunkSystem(true, 2);
    private final Chunk chunk = mock(Chunk.class);
    private final AtomicInteger completions = new AtomicInteger();
    private ChunkStorage storage;

    @BeforeEach
    void setUp() {
        this.storage = new ChunkStorage(this.system, this.directory);
    }

    @AfterEach
    void tearDown() {
        this.system.runIo(RegionFileCache::a);
        this.system.shutdown();
    }

    @Test
    void generatesMissingChunk() {
        ChunkTask task = create(true, (_, _) -> this.chunk);
        task.start();

        assertThat(task.join()).isEqualTo(new PreparedChunk(this.chunk, null, true));
    }

    @Test
    void doesNotGenerateIfNotRequested() {
        ChunkTask task = create(false, (_, _) -> this.chunk);
        task.start();

        assertThat(task.join()).isNull();
    }

    @Test
    void loadsExistingChunk() {
        this.storage.write(1, 2, new byte[]{1}, () -> {});
        PreparedChunk loaded = new PreparedChunk(this.chunk, new NBTTagCompound(), false);
        ChunkTask task = new ChunkTask(1, 2, true, ChunkPriority.NORMAL, this.storage, (_, _, _) -> loaded,
                (_, _) -> {
                    throw new AssertionError();
                }, _ -> {});
        task.start();

        assertThat(task.join()).isSameAs(loaded);
    }

    @Test
    void generatesUnreadableChunk() {
        this.storage.write(1, 2, new byte[]{1}, () -> {});
        ChunkTask task = new ChunkTask(1, 2, true, ChunkPriority.NORMAL, this.storage, (_, _, _) -> {
            throw new IOException("expected");
        }, (_, _) -> this.chunk, _ -> {});
        task.start();

        assertThat(task.join().isNew()).isTrue();
    }

    @Test
    void propagatesGeneratorFailure() {
        ChunkTask task = create(true, (_, _) -> {
            throw new IllegalArgumentException("expected");
        });
        task.start();

        assertThatThrownBy(task::join).isInstanceOf(IllegalArgumentException.class).hasMessage("expected");
    }

    @Test
    void cancelledTaskNeverCompletes() {
        CountDownLatch gate = new CountDownLatch(1);
        this.system.getIo().submit(new PrioritizedTask(() -> {
            try {
                gate.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }), ChunkPriority.BLOCKING);
        ChunkTask cancelled = create(true, (_, _) -> this.chunk);
        cancelled.start();
        cancelled.cancel();
        ChunkTask other = create(true, (_, _) -> this.chunk);
        other.start();
        gate.countDown();
        other.join();
        this.system.runIo(() -> {});

        assertThat(this.completions.get()).isLessThanOrEqualTo(1);
    }

    @Test
    void failingCallbackDoesNotAffectOthers() {
        ChunkTask task = create(true, (_, _) -> this.chunk);
        List<String> called = new ArrayList<>();
        task.addCallback(_ -> {
            throw new IllegalStateException("expected");
        });
        task.addCallback(_ -> called.add("second"));
        assertThat(task.isNeeded()).isTrue();
        task.runCallbacks(null);

        assertThat(called).containsExactly("second");
        assertThat(task.isNeeded()).isFalse();
    }

    private ChunkTask create(boolean generate, ChunkTask.TerrainGenerator generator) {
        return new ChunkTask(1, 2, generate, ChunkPriority.NORMAL, this.storage, (_, _, _) -> null, generator,
                _ -> this.completions.incrementAndGet());
    }
}
