package com.legacyminecraft.poseidon.world.chunk;

import net.minecraft.server.Chunk;
import net.minecraft.server.NBTTagCompound;
import org.jspecify.annotations.Nullable;

/**
 * A chunk that has its terrain, but has not been added to the world yet.
 *
 * @param chunk the chunk
 * @param level the data to load entities and tile entities from, or
 *     {@code null} if there are none
 * @param isNew whether the chunk was generated instead of loaded
 */
public record PreparedChunk(Chunk chunk, @Nullable NBTTagCompound level, boolean isNew) {
}
