package net.minecraft.server;

import org.jspecify.annotations.Nullable;

public interface IChunkProvider {

    boolean isChunkLoaded(int i, int j);

    Chunk getOrCreateChunk(int i, int j);

    Chunk getChunkAt(int i, int j);

    void getChunkAt(IChunkProvider ichunkprovider, int i, int j);

    boolean saveChunks(boolean flag, @Nullable IProgressUpdate iprogressupdate);

    boolean unloadChunks();

    boolean canSave();

    // Poseidon start - async chunk system
    // Generates a chunk without accessing other chunks, Chunk#propagateLighting must be called afterwards
    default Chunk generateTerrain(int i, int j) {
        return getOrCreateChunk(i, j);
    }
    // Poseidon end
}
