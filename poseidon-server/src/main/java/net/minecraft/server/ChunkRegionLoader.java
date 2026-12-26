package net.minecraft.server;

import com.legacyminecraft.poseidon.Poseidon;
import com.legacyminecraft.poseidon.world.chunk.ChunkStorage;
import com.legacyminecraft.poseidon.world.chunk.PreparedChunk;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;

public class ChunkRegionLoader implements IChunkLoader {

    private final File a;
    private final ChunkStorage storage; // Poseidon - async chunk system

    public ChunkRegionLoader(File file1) {
        this.a = file1;
        this.storage = new ChunkStorage(Poseidon.getChunkSystem(), file1); // Poseidon - async chunk system
    }

    // Poseidon start - async chunk system
    public ChunkStorage getStorage() {
        return this.storage;
    }

    public @Nullable Chunk a(World world, int i, int j) throws IOException {
        DataInputStream datainputstream = this.storage.read(i, j);
        PreparedChunk prepared = datainputstream == null ? null : readTerrain(world, i, j, datainputstream);
        if (prepared == null) {
            return null;
        }

        Chunk chunk = prepared.chunk();
        chunk.propagateLighting();
        ChunkLoader.loadEntities(chunk, world, prepared.level());
        return chunk;
    }

    // Can be called on any thread
    public @Nullable PreparedChunk readTerrain(World world, int i, int j, DataInputStream datainputstream) throws IOException {
        NBTTagCompound nbttagcompound = CompressedStreamTools.a((DataInput) datainputstream);

        if (!nbttagcompound.hasKey("Level")) {
            System.out.println("Chunk file at " + i + "," + j + " is missing level data, skipping");
            return null;
        } else if (!nbttagcompound.k("Level").hasKey("Blocks")) {
            System.out.println("Chunk file at " + i + "," + j + " is missing block data, skipping");
            return null;
        } else {
            NBTTagCompound level = nbttagcompound.k("Level");
            Chunk chunk = ChunkLoader.loadTerrain(world, level);

            if (!chunk.a(i, j)) {
                System.out.println("Chunk file at " + i + "," + j + " is in the wrong location; relocating. (Expected " + i + ", " + j + ", got " + chunk.x + ", " + chunk.z + ")");
                level.a("xPos", i);
                level.a("zPos", j);
                chunk = ChunkLoader.loadTerrain(world, level);
            }

            chunk.h();
            chunk.initSections();
            return new PreparedChunk(chunk, level, false);
        }
    }
    // Poseidon end

    public void a(World world, Chunk chunk) {
        // Poseidon start - async chunk system
        try {
            NBTTagCompound nbttagcompound = new NBTTagCompound();
            NBTTagCompound nbttagcompound1 = new NBTTagCompound();

            nbttagcompound.a("Level", (NBTBase) nbttagcompound1);
            ChunkLoader.a(chunk, world, nbttagcompound1);

            // Serialize the chunk here, as it can be modified while other threads are saving it
            ByteArrayOutputStream bytearrayoutputstream = new ByteArrayOutputStream(96 * 1024);
            CompressedStreamTools.a(nbttagcompound, (DataOutput) new DataOutputStream(bytearrayoutputstream));
            this.storage.write(chunk.x, chunk.z, bytearrayoutputstream.toByteArray(), world::k);

            WorldData worlddata = world.q();
            worlddata.b(worlddata.g() + this.storage.takeSizeDelta());
        } catch (Exception exception) {
            exception.printStackTrace();
        }
        // Poseidon end
    }

    public void b(World world, Chunk chunk) {}

    public void a() {}

    public void b() {
        this.storage.flush(); // Poseidon - async chunk system
    }
}
