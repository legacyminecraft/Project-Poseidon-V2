package net.minecraft.server;

public class WorldProviderSky extends WorldProvider {

    public WorldProviderSky() {}

    public void a() {
        this.b = new WorldChunkManagerHell(BiomeBase.SKY, 0.5D, 0.0D);
        this.dimension = 1;
    }

    public IChunkProvider getChunkProvider() {
        return new ChunkProviderSky(this.a, this.a.getSeed());
    }

    // Poseidon start - async chunk system
    // The returned provider shares no state with the world, so it can generate terrain on another thread
    public IChunkProvider createTerrainProvider() {
        return new ChunkProviderSky(this.a, this.a.getSeed(), new WorldChunkManagerHell(BiomeBase.SKY, 0.5D, 0.0D));
    }
    // Poseidon end

    public float a(long i, float f) {
        return 0.0F;
    }

    public boolean canSpawn(int i, int j) {
        int k = this.a.a(i, j);

        return k != 0 && Block.byId[k].material.isSolid();
    }
}
