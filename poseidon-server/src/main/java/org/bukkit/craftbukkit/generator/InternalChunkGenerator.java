package org.bukkit.craftbukkit.generator;

import net.minecraft.server.IChunkProvider;
import org.bukkit.generator.ChunkGenerator;

public abstract class InternalChunkGenerator extends ChunkGenerator implements IChunkProvider {

    // Poseidon start - async chunk system
    /**
     * Returns whether {@link #generateTerrain(int, int)} can be called on any
     * thread, and by multiple threads at once.
     */
    public abstract boolean canGenerateAsync();
    // Poseidon end
}
