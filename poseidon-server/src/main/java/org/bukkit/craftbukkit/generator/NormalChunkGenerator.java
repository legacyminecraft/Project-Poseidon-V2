package org.bukkit.craftbukkit.generator;

import com.legacyminecraft.poseidon.Poseidon;
import net.minecraft.server.Chunk;
import net.minecraft.server.IChunkProvider;
import net.minecraft.server.IProgressUpdate;
import net.minecraft.server.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.generator.BlockPopulator;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;

public class NormalChunkGenerator extends InternalChunkGenerator {
    private final IChunkProvider provider;

    // Poseidon start - async chunk system
    private final World world;
    private final Queue<IChunkProvider> terrainProviders = new ConcurrentLinkedQueue<>();
    // Poseidon end

    public NormalChunkGenerator(World world, long seed) {
        this.world = world; // Poseidon - async chunk system
        this.provider = world.worldProvider.getChunkProvider();
    }

    public byte[] generate(org.bukkit.World world, Random random, int x, int z) {
        throw new UnsupportedOperationException("Not supported.");
    }

    public boolean canSpawn(org.bukkit.World world, int x, int z) {
        return ((CraftWorld) world).getHandle().worldProvider.canSpawn(x, z);
    }

    public List<BlockPopulator> getDefaultPopulators(org.bukkit.World world) {
        return new ArrayList<>();
    }

    public boolean isChunkLoaded(int i, int i1) {
        return this.provider.isChunkLoaded(i, i1);
    }

    public Chunk getOrCreateChunk(int i, int i1) {
        return this.provider.getOrCreateChunk(i, i1);
    }

    // Poseidon start - async chunk system
    @Override
    public boolean canGenerateAsync() {
        return true;
    }

    @Override
    public Chunk generateTerrain(int x, int z) {
        if (!Poseidon.getChunkSystem().isEnabled()) {
            return this.provider.generateTerrain(x, z);
        }

        IChunkProvider terrainProvider = this.terrainProviders.poll();
        if (terrainProvider == null) {
            terrainProvider = this.world.worldProvider.createTerrainProvider();
        }
        try {
            return terrainProvider.generateTerrain(x, z);
        } finally {
            this.terrainProviders.add(terrainProvider);
        }
    }
    // Poseidon end

    public Chunk getChunkAt(int i, int i1) {
        return this.provider.getChunkAt(i, i1);
    }

    public void getChunkAt(IChunkProvider icp, int i, int i1) {
        this.provider.getChunkAt(icp, i, i1);
    }

    public boolean saveChunks(boolean bln, @Nullable IProgressUpdate ipu) {
        return this.provider.saveChunks(bln, ipu);
    }

    public boolean unloadChunks() {
        return this.provider.unloadChunks();
    }

    public boolean canSave() {
        return this.provider.canSave();
    }
}
