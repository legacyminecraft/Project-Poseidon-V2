package org.bukkit.generator;

import com.legacyminecraft.poseidon.PoseidonBackport;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A chunk generator is responsible for the initial shaping of an entire chunk.
 * For example, the nether chunk generator should shape netherrack and soulsand
 */
public abstract class ChunkGenerator {
    /**
     * Shapes the chunk for the given coordinates.<br />
     * <br />
     * This method should return a byte[32768] in the following format:
     * <pre>
     * for (int x = 0; x < 16; x++) {
     *     for (int z = 0; z < 16; z++) {
     *         for (int y = 0; y < 128; y++) {
     *             // result[(x * 16 + z) * 128 + y] = ??;
     *         }
     *     }
     * }
     * </pre>
     *
     * Note that this method should <b>never</b> attempt to get the Chunk at
     * the passed coordinates, as doing so may cause an infinite loop
     *
     * @param world The world this chunk will be used for
     * @param random The random generator to use
     * @param x The X-coordinate of the chunk
     * @param z The Z-coordinate of the chunk
     * @return byte[] containing the types for each block created by this generator
     */
    public abstract byte[] generate(World world, Random random, int x, int z);

    // Poseidon start - backport async chunk API
    /**
     * Gets if this generator is parallel capable.
     * <p>
     * If this returns {@code true}, {@link #generate(World, Random, int, int)}
     * may be called on any thread, and for multiple chunks at once. It must
     * not access any blocks, entities or chunks of the world in that case.
     * Otherwise, chunks are always generated on the main thread.
     *
     * @return {@code true} if this generator is parallel capable
     */
    @PoseidonBackport
    public boolean isParallelCapable() {
        return false;
    }
    // Poseidon end

    /**
     * Tests if the specified location is valid for a natural spawn position
     *
     * @param world The world we're testing on
     * @param x X-coordinate of the block to test
     * @param z Z-coordinate of the block to test
     * @return true if the location is valid, otherwise false
     */
    public boolean canSpawn(World world, int x, int z) {
        Block highest = world.getBlockAt(x, world.getHighestBlockYAt(x, z), z);

        return switch (world.getEnvironment()) {
            case NETHER -> true;
            case SKYLANDS -> highest.getType() != Material.AIR
                    && highest.getType() != Material.WATER
                    && highest.getType() != Material.LAVA;
            default -> highest.getType() == Material.SAND
                    || highest.getType() == Material.GRAVEL;
        };
    }

    /**
     * Gets a list of default {@link BlockPopulator}s to apply to a given world
     *
     * @param world World to apply to
     * @return List containing any amount of BlockPopulators
     */
    public List<BlockPopulator> getDefaultPopulators(World world) {
        return new ArrayList<>();
    }

    /**
     * Gets a fixed spawn location to use for a given world.
     *
     * A null value is returned if a world should not use a fixed spawn point,
     * and will instead attempt to find one randomly.
     *
     * @param world The world to locate a spawn point for
     * @param random Random generator to use in the calculation
     * @return Location containing a new spawn point, otherwise null
     */
    public @Nullable Location getFixedSpawnLocation(World world, Random random) {
        return null;
    }
}
