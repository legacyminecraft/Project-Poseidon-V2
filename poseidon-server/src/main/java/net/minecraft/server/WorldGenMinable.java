package net.minecraft.server;

import java.util.Random;

public class WorldGenMinable extends WorldGenerator {

    // Poseidon start
    private static final WorldGenMinable COAL_ORE = new WorldGenMinable(Block.COAL_ORE.id, 16, 128, false);
    private static final WorldGenMinable IRON_ORE = new WorldGenMinable(Block.IRON_ORE.id, 8, 64, false);
    private static final WorldGenMinable GOLD_ORE = new WorldGenMinable(Block.GOLD_ORE.id, 8, 32, false);
    private static final WorldGenMinable REDSTONE_ORE = new WorldGenMinable(Block.REDSTONE_ORE.id, 7, 16, false);
    private static final WorldGenMinable DIAMOND_ORE = new WorldGenMinable(Block.DIAMOND_ORE.id, 7, 16, false);
    private static final WorldGenMinable LAPIS_ORE = new WorldGenMinable(Block.LAPIS_ORE.id, 6, 16, true);
    // Poseidon end

    private int a;
    private int b;

    // Poseidon start
    private int maxY;
    private boolean triangular;
    // Poseidon end

    public WorldGenMinable(int i, int j) {
        this.a = i;
        this.b = j;
    }

    // Poseidon start
    public WorldGenMinable(int i, int j, int maxY, boolean triangular) {
        this(i, j);
        this.maxY = maxY;
        this.triangular = triangular;
    }

    public static void generateOres(World world, Random random, int k, int l, boolean dryRun) {
        COAL_ORE.generate(world, random, k, l, 20, dryRun);
        IRON_ORE.generate(world, random, k, l, 20, dryRun);
        GOLD_ORE.generate(world, random, k, l, 2, dryRun);
        REDSTONE_ORE.generate(world, random, k, l, 8, dryRun);
        DIAMOND_ORE.generate(world, random, k, l, 1, dryRun);
        LAPIS_ORE.generate(world, random, k, l, 1, dryRun);
    }

    private void generate(World world, Random random, int k, int l, int count, boolean dryRun) {
        for (int n = 0; n < count; ++n) {
            int x = k + random.nextInt(16);
            int y = random.nextInt(this.maxY);
            if (this.triangular) {
                y += random.nextInt(this.maxY);
            }
            int z = l + random.nextInt(16);
            this.a(world, random, x, y, z, dryRun);
        }
    }
    // Poseidon end

    public boolean a(World world, Random random, int i, int j, int k) {
        // Poseidon start
        return this.a(world, random, i, j, k, false);
    }

    private boolean a(World world, Random random, int i, int j, int k, boolean dryRun) {
        // Poseidon end
        float f = random.nextFloat() * 3.1415927F;
        double d0 = (float) (i + 8) + MathHelper.sin(f) * (float) this.b / 8.0F;
        double d1 = (float) (i + 8) - MathHelper.sin(f) * (float) this.b / 8.0F;
        double d2 = (float) (k + 8) + MathHelper.cos(f) * (float) this.b / 8.0F;
        double d3 = (float) (k + 8) - MathHelper.cos(f) * (float) this.b / 8.0F;
        double d4 = j + random.nextInt(3) + 2;
        double d5 = j + random.nextInt(3) + 2;

        for (int l = 0; l <= this.b; ++l) {
            double d6 = d0 + (d1 - d0) * (double) l / (double) this.b;
            double d7 = d4 + (d5 - d4) * (double) l / (double) this.b;
            double d8 = d2 + (d3 - d2) * (double) l / (double) this.b;
            double d9 = random.nextDouble() * (double) this.b / 16.0D;
            double d10 = (double) (MathHelper.sin((float) l * 3.1415927F / (float) this.b) + 1.0F) * d9 + 1.0D;
            double d11 = (double) (MathHelper.sin((float) l * 3.1415927F / (float) this.b) + 1.0F) * d9 + 1.0D;
            if (dryRun) continue; // Poseidon - only consume the random
            int i1 = MathHelper.floor(d6 - d10 / 2.0D);
            int j1 = MathHelper.floor(d7 - d11 / 2.0D);
            int k1 = MathHelper.floor(d8 - d10 / 2.0D);
            int l1 = MathHelper.floor(d6 + d10 / 2.0D);
            int i2 = MathHelper.floor(d7 + d11 / 2.0D);
            int j2 = MathHelper.floor(d8 + d10 / 2.0D);

            for (int k2 = i1; k2 <= l1; ++k2) {
                double d12 = ((double) k2 + 0.5D - d6) / (d10 / 2.0D);

                if (d12 * d12 < 1.0D) {
                    for (int l2 = j1; l2 <= i2; ++l2) {
                        double d13 = ((double) l2 + 0.5D - d7) / (d11 / 2.0D);

                        if (d12 * d12 + d13 * d13 < 1.0D) {
                            for (int i3 = k1; i3 <= j2; ++i3) {
                                double d14 = ((double) i3 + 0.5D - d8) / (d10 / 2.0D);

                                if (d12 * d12 + d13 * d13 + d14 * d14 < 1.0D && world.getTypeId(k2, l2, i3) == Block.STONE.id) {
                                    world.setRawTypeId(k2, l2, i3, this.a);
                                }
                            }
                        }
                    }
                }
            }
        }

        return true;
    }
}
