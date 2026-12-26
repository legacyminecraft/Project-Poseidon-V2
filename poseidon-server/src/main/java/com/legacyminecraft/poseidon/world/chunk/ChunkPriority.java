package com.legacyminecraft.poseidon.world.chunk;

public enum ChunkPriority {
    /** The main thread is waiting for the result. */
    BLOCKING,
    HIGH,
    NORMAL;

    public boolean isHigherThan(ChunkPriority other) {
        return ordinal() < other.ordinal();
    }
}
