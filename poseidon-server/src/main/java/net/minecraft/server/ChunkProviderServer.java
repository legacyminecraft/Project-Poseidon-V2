package net.minecraft.server;

import com.legacyminecraft.poseidon.Poseidon;
import com.legacyminecraft.poseidon.util.ChunkPos;
import com.legacyminecraft.poseidon.world.chunk.ChunkPriority;
import com.legacyminecraft.poseidon.world.chunk.ChunkSystem;
import com.legacyminecraft.poseidon.world.chunk.ChunkTask;
import com.legacyminecraft.poseidon.world.chunk.PluginChunkTickets;
import com.legacyminecraft.poseidon.world.chunk.PreparedChunk;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.generator.InternalChunkGenerator;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkPopulateEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.generator.BlockPopulator;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

public class ChunkProviderServer implements IChunkProvider {

    private static final Logger log = LoggerFactory.getLogger(ChunkProviderServer.class); // Poseidon

    // CraftBukkit start
    public LongLinkedOpenHashSet unloadQueue = new LongLinkedOpenHashSet(); // Poseidon - LongHashset -> LongLinkedOpenHashSet
    public Chunk emptyChunk;
    public IChunkProvider chunkProvider; // CraftBukkit
    private @Nullable ChunkRegionLoader e; // Poseidon - async chunk system
    public boolean forceChunkLoad = false;
    public Long2ObjectOpenHashMap<Chunk> chunks = new Long2ObjectOpenHashMap<>(); // Poseidon - LongHashtable -> Long2ObjectOpenHashMap
    //public List<Chunk> chunkList = new ArrayList<>(); // Poseidon - remove
    public WorldServer world;
    // CraftBukkit end

    // Poseidon start - async chunk system
    private static final int MAX_PENDING_WRITES = 1024;
    private final ChunkSystem chunkSystem = Poseidon.getChunkSystem();
    private final Long2ObjectOpenHashMap<ChunkTask> chunkTasks = new Long2ObjectOpenHashMap<>();
    private final Queue<ChunkTask> completedTasks = new ConcurrentLinkedQueue<>();
    private final PluginChunkTickets tickets = new PluginChunkTickets();
    // Poseidon end

    public ChunkProviderServer(WorldServer worldserver, IChunkLoader ichunkloader, IChunkProvider ichunkprovider) {
        this.emptyChunk = new EmptyChunk(worldserver, new byte['\u8000'], 0, 0);
        this.world = worldserver;
        this.e = (ChunkRegionLoader) ichunkloader; // Poseidon - async chunk system
        this.chunkProvider = ichunkprovider;
    }

    public boolean isChunkLoaded(int i, int j) {
        return this.chunks.containsKey(ChunkPos.of(i, j)); // CraftBukkit // Poseidon
    }

    public void queueUnload(int i, int j) {
        ChunkCoordinates chunkcoordinates = this.world.getSpawn();
        int k = i * 16 + 8 - chunkcoordinates.x;
        int l = j * 16 + 8 - chunkcoordinates.z;
        short short1 = 128;

        if (k < -short1 || k > short1 || l < -short1 || l > short1 || !(this.world.keepSpawnInMemory)) { // CraftBukkit - added 'this.world.keepSpawnInMemory'
            this.unloadQueue.add(ChunkPos.of(i, j)); // CraftBukkit // Poseidon
        }
    }

    // Poseidon start - async chunk system
    public Chunk getChunkAt(int i, int j) {
        return getChunkAt(i, j, true);
    }

    public @Nullable Chunk getChunkAt(int i, int j, boolean generate) {
        long key = ChunkPos.of(i, j);
        Chunk chunk = this.chunks.get(key);
        if (chunk != null) {
            this.unloadQueue.remove(key);
            return chunk;
        }

        checkMainThread();
        this.unloadQueue.remove(key);
        return finishTask(getOrStartTask(i, j, generate, ChunkPriority.BLOCKING));
    }

    public void requestChunk(int i, int j, boolean generate, ChunkPriority priority, Consumer<? super org.bukkit.@Nullable Chunk> callback) {
        long key = ChunkPos.of(i, j);
        this.unloadQueue.remove(key);
        Chunk chunk = this.chunks.get(key);

        if (chunk == null && !this.chunkSystem.isEnabled()) {
            try {
                chunk = getChunkAt(i, j, generate);
            } catch (Exception exception) {
                log.error("Failed to load chunk ({}, {})", i, j, exception);
            }
        } else if (chunk == null) {
            getOrStartTask(i, j, generate, priority).addCallback(callback);
            return;
        }

        ChunkTask.runCallback(callback, chunk == null ? null : chunk.bukkitChunk);
    }

    public void requestChunkForPlayer(int i, int j) {
        long key = ChunkPos.of(i, j);
        this.unloadQueue.remove(key);
        if (this.chunks.containsKey(key)) {
            return;
        }

        if (this.chunkSystem.isEnabled()) {
            getOrStartTask(i, j, true, ChunkPriority.NORMAL).setRequestedByPlayers(true);
        } else {
            getChunkAt(i, j);
        }
    }

    public void cancelPlayerRequest(int i, int j) {
        long key = ChunkPos.of(i, j);
        ChunkTask task = this.chunkTasks.get(key);
        if (task != null) {
            task.setRequestedByPlayers(false);
            if (!task.isNeeded()) {
                task.cancel();
                this.chunkTasks.remove(key);
            }
        }
    }

    public void prefetchSpawnArea(int radius) {
        if (!this.chunkSystem.isEnabled()) {
            return;
        }

        ChunkCoordinates spawn = this.world.getSpawn();
        for (int x = -radius; x <= radius; x += 16) {
            for (int z = -radius; z <= radius; z += 16) {
                requestChunkForPlayer(spawn.x + x >> 4, spawn.z + z >> 4);
            }
        }
    }

    private ChunkTask getOrStartTask(int i, int j, boolean generate, ChunkPriority priority) {
        long key = ChunkPos.of(i, j);
        ChunkTask task = this.chunkTasks.get(key);
        if (task != null) {
            if (generate) {
                task.requestGeneration();
            }
            task.raisePriority(priority);
            return task;
        }

        InternalChunkGenerator generator = (InternalChunkGenerator) this.chunkProvider;
        task = new ChunkTask(i, j, generate, priority, this.e.getStorage(),
                (x, z, input) -> this.e.readTerrain(this.world, x, z, input),
                generator.canGenerateAsync() ? generator::generateTerrain : null,
                completedTask -> {
                    this.completedTasks.add(completedTask);
                    if (this.chunkSystem.isEnabled()) {
                        // Allows the main thread to use the remaining time of the current tick
                        ((CraftServer) Bukkit.getServer()).getServer().wakeUpPrimaryThread();
                    }
                });
        this.chunkTasks.put(key, task);
        task.start();
        return task;
    }

    public void finishCompletedTasks(long deadline, boolean atLeastOne) {
        boolean proceed = atLeastOne;
        while (proceed || System.nanoTime() - deadline < 0) {
            ChunkTask task = this.completedTasks.poll();
            if (task == null) {
                return;
            }
            if (this.chunkTasks.get(ChunkPos.of(task.getX(), task.getZ())) != task) {
                continue; // Cancelled, or already finished by a blocking request
            }

            proceed = false;
            try {
                finishTask(task);
            } catch (Exception exception) {
                log.error("Failed to load chunk ({}, {})", task.getX(), task.getZ(), exception);
            }
            while (System.nanoTime() - deadline < 0 && this.world.doLighting()) {
                ;
            }
        }
    }

    private @Nullable Chunk finishTask(ChunkTask task) {
        int i = task.getX();
        int j = task.getZ();
        Chunk chunk = null;

        try {
            PreparedChunk prepared = task.join();
            this.chunkTasks.remove(ChunkPos.of(i, j), task);

            // The chunk may have been added in the meantime, e.g. by regenerating it
            chunk = this.chunks.get(ChunkPos.of(i, j));
            if (chunk == null) {
                chunk = addPreparedChunk(i, j, prepared, task.shouldGenerate());
            }
            return chunk;
        } finally {
            this.chunkTasks.remove(ChunkPos.of(i, j), task);
            task.runCallbacks(chunk == null ? null : chunk.bukkitChunk);
        }
    }

    private @Nullable Chunk addPreparedChunk(int i, int j, @Nullable PreparedChunk prepared, boolean generate) {
        Chunk chunk = null;
        boolean newChunk = false;

        if (prepared != null) {
            chunk = prepared.chunk();
            newChunk = prepared.isNew();
            chunk.propagateLighting();
            if (prepared.level() != null) {
                try {
                    ChunkLoader.loadEntities(chunk, this.world, prepared.level());
                    chunk.r = this.world.getTime();
                } catch (Exception exception) {
                    log.error("Failed to load entities of chunk ({}, {})", i, j, exception);
                    chunk = null;
                }
            }
        }

        if (chunk == null) {
            if (!generate) {
                return null;
            }
            chunk = this.chunkProvider.getOrCreateChunk(i, j);
            newChunk = true;
        }

        addChunk(chunk, i, j);

        org.bukkit.Server server = this.world.getServer();
        if (server != null) {
            /*
             * If it's a new world, the first few chunks are generated inside
             * the World constructor. We can't reliably alter that, so we have
             * no way of creating a CraftWorld/CraftServer at that point.
             */
            server.getPluginManager().callEvent(new ChunkLoadEvent(chunk.bukkitChunk, newChunk));
        }

        populateChunksAround(chunk, i, j);
        return chunk;
    }

    public void addChunk(Chunk chunk, int i, int j) {
        this.chunks.put(ChunkPos.of(i, j), chunk);
        this.world.clearChunkCache();
        chunk.loadNOP();
        chunk.addEntities();
    }

    public void removeChunk(int i, int j) {
        this.chunks.remove(ChunkPos.of(i, j));
        this.world.clearChunkCache();
    }

    public void populateChunksAround(Chunk chunk, int i, int j) {
        if (!chunk.done && isChunkLoaded(i + 1, j + 1) && isChunkLoaded(i, j + 1) && isChunkLoaded(i + 1, j)) {
            getChunkAt(this, i, j);
        }

        if (isChunkLoaded(i - 1, j) && !getOrCreateChunk(i - 1, j).done && isChunkLoaded(i - 1, j + 1) && isChunkLoaded(i, j + 1) && isChunkLoaded(i - 1, j)) {
            getChunkAt(this, i - 1, j);
        }

        if (isChunkLoaded(i, j - 1) && !getOrCreateChunk(i, j - 1).done && isChunkLoaded(i + 1, j - 1) && isChunkLoaded(i, j - 1) && isChunkLoaded(i + 1, j)) {
            getChunkAt(this, i, j - 1);
        }

        if (isChunkLoaded(i - 1, j - 1) && !getOrCreateChunk(i - 1, j - 1).done && isChunkLoaded(i - 1, j - 1) && isChunkLoaded(i, j - 1) && isChunkLoaded(i - 1, j)) {
            getChunkAt(this, i - 1, j - 1);
        }
    }

    public boolean isChunkGenerated(int i, int j) {
        return isChunkLoaded(i, j) || (this.e != null && this.e.getStorage().exists(i, j));
    }

    public PluginChunkTickets getTickets() {
        return this.tickets;
    }

    public void close() {
        List<ChunkTask> tasks = new ArrayList<>(this.chunkTasks.values());
        this.chunkTasks.clear();
        this.completedTasks.clear();
        tasks.forEach(ChunkTask::cancel);
        tasks.forEach(task -> task.runCallbacks(null));
        if (this.e != null) {
            this.e.getStorage().flush();
        }
    }

    private static void checkMainThread() {
        if (!Bukkit.isPrimaryThread()) {
            throw new IllegalStateException("Chunks may only be loaded synchronously. Use World#getChunkAtAsync instead.");
        }
    }
    // Poseidon end

    public Chunk getOrCreateChunk(int i, int j) {
        // CraftBukkit start
        Chunk chunk = this.chunks.get(ChunkPos.of(i, j)); // Poseidon

        try {
            chunk = chunk == null ? (!this.world.isLoading && !this.forceChunkLoad ? this.emptyChunk : this.getChunkAt(i, j)) : chunk;
        } catch (Exception e) {
            // Poseidon start - regenerate corrupt chunks
            log.error("Error occurred while loading chunk ({}, {})", i, j, e);
            if (this.world.getConfig().chunks.regenerateCorruptChunks) {
                log.info("Regenerating chunk ({}, {})", i, j);
                chunk = this.emptyChunk;
            }
            // Poseidon end
        }

        if (chunk == this.emptyChunk) return chunk;
        if (i != chunk.x || j != chunk.z) {
            // Poseidon - use slf4j logger
            log.error("Chunk ({}, {}) stored at ({}, {})", chunk.x, chunk.z, i, j);
            Throwable ex = new Throwable();
            ex.fillInStackTrace();
            ex.printStackTrace();
        }
        return chunk;
        // CraftBukkit end
    }

    public @Nullable Chunk loadChunk(int i, int j) { // CraftBukkit - private -> public
        if (this.e == null) {
            return null;
        } else {
            try {
                Chunk chunk = this.e.a(this.world, i, j);

                if (chunk != null) {
                    chunk.r = this.world.getTime();
                }

                return chunk;
            } catch (Exception exception) {
                exception.printStackTrace();
                return null;
            }
        }
    }

    public void saveChunkNOP(Chunk chunk) { // CraftBukkit - private -> public
        if (this.e != null) {
            try {
                this.e.b(this.world, chunk);
            } catch (Exception exception) {
                exception.printStackTrace();
            }
        }
    }

    public void saveChunk(Chunk chunk) { // CraftBukkit - private -> public
        if (this.e != null) {
            try {
                chunk.r = this.world.getTime();
                this.e.a(this.world, chunk);
            } catch (Exception ioexception) { // CraftBukkit - IOException -> Exception
                ioexception.printStackTrace();
            }
        }
    }

    public void getChunkAt(IChunkProvider ichunkprovider, int i, int j) {
        Chunk chunk = this.getOrCreateChunk(i, j);

        if (!chunk.done) {
            chunk.done = true;
            if (this.chunkProvider != null) {
                this.chunkProvider.getChunkAt(ichunkprovider, i, j);

                // CraftBukkit start
                BlockSand.instaFall = true;
                Random random = new Random();
                random.setSeed(this.world.getSeed());
                long xRand = random.nextLong() / 2L * 2L + 1L;
                long zRand = random.nextLong() / 2L * 2L + 1L;
                random.setSeed((long) i * xRand + (long) j * zRand ^ this.world.getSeed());

                org.bukkit.World world = this.world.getWorld();
                if (world != null) {
                    for (BlockPopulator populator : world.getPopulators()) {
                        populator.populate(world, random, chunk.bukkitChunk);
                    }
                }
                BlockSand.instaFall = false;
                this.world.getServer().getPluginManager().callEvent(new ChunkPopulateEvent(chunk.bukkitChunk));
                // CraftBukkit end

                chunk.f();
            }
        }
    }

    public boolean saveChunks(boolean flag, @Nullable IProgressUpdate iprogressupdate) {
        int i = 0;

        // Poseidon - iterate directly over values
        for (Chunk chunk : this.chunks.values()) {
            if (flag && !chunk.p) {
                this.saveChunkNOP(chunk);
            }

            if (chunk.a(flag)) {
                this.saveChunk(chunk);
                chunk.o = false;
                ++i;
                if (i == 24 && !flag) {
                    return false;
                }
            }
        }

        if (flag) {
            if (this.e == null) {
                return true;
            }

            this.e.b();
        }

        return true;
    }

    public boolean unloadChunks() {
        if (!this.world.canSave) {
            // CraftBukkit start
            org.bukkit.Server server = this.world.getServer();
            // Poseidon start - async chunk system
            // Don't unload chunks faster than they can be written
            boolean canUnload = this.e == null || this.e.getStorage().getPendingWriteCount() < MAX_PENDING_WRITES;
            for (int i = 0; canUnload && i < 50 && !this.unloadQueue.isEmpty(); i++) {
                long chunkcoordinates = this.unloadQueue.removeFirstLong();
                if (this.tickets.hasTickets(chunkcoordinates)) {
                    continue;
                }
                // Poseidon end
                Chunk chunk = this.chunks.get(chunkcoordinates);
                if (chunk == null) continue;

                ChunkUnloadEvent event = new ChunkUnloadEvent(chunk.bukkitChunk);
                server.getPluginManager().callEvent(event);
                if (!event.isCancelled()) {
                    chunk.removeEntities();
                    this.saveChunk(chunk);
                    this.saveChunkNOP(chunk);
                    // this.unloadQueue.remove(integer);
                    removeChunk(chunk.x, chunk.z); // Poseidon - async chunk system
                    //this.chunkList.remove(chunk); // Poseidon
                }
            }
            // CraftBukkit end

            if (this.e != null) {
                this.e.a();
            }
        }

        return this.chunkProvider.unloadChunks();
    }

    public boolean canSave() {
        return !this.world.canSave;
    }
}
