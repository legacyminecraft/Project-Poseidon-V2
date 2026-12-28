package org.bukkit.craftbukkit.block;

import net.minecraft.server.BiomeBase;
import net.minecraft.server.BlockFire;
import net.minecraft.server.BlockIce;
import net.minecraft.server.BlockRedstoneWire;
import net.minecraft.server.BlockTNT;
import net.minecraft.server.Item;
import org.bukkit.Chunk;
import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.PistonMoveReaction;
import org.bukkit.craftbukkit.CraftChunk;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BlockVector;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class CraftBlock implements Block {
    private final CraftChunk chunk;
    private final int x;
    private final int y;
    private final int z;

    public CraftBlock(CraftChunk chunk, int x, int y, int z) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.chunk = chunk;
    }

    public World getWorld() {
        return this.chunk.getWorld();
    }

    public Location getLocation() {
        return new Location(getWorld(), this.x, this.y, this.z);
    }

    public BlockVector getVector() {
        return new BlockVector(this.x, this.y, this.z);
    }

    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    public int getZ() {
        return this.z;
    }

    public Chunk getChunk() {
        return this.chunk;
    }

    public void setData(final byte data) {
        this.chunk.getHandle().world.setData(this.x, this.y, this.z, data);
    }

    public void setData(final byte data, boolean applyPhysics) {
        if (applyPhysics) {
            this.chunk.getHandle().world.setData(this.x, this.y, this.z, data);
        } else {
            this.chunk.getHandle().world.setRawData(this.x, this.y, this.z, data);
        }
    }

    public byte getData() {
        return (byte) this.chunk.getHandle().world.getData(this.x, this.y, this.z); // Poseidon - use World::getData
    }

    public void setType(final Material type) {
        setTypeId(type.getId());
    }

    public boolean setTypeId(final int type) {
        return this.chunk.getHandle().world.setTypeId(this.x, this.y, this.z, type);
    }

    public boolean setTypeId(final int type, final boolean applyPhysics) {
        if (applyPhysics) {
            return setTypeId(type);
        } else {
            return this.chunk.getHandle().world.setRawTypeId(this.x, this.y, this.z, type);
        }
    }

    public boolean setTypeIdAndData(final int type, final byte data, final boolean applyPhysics) {
        if (applyPhysics) {
            return this.chunk.getHandle().world.setTypeIdAndData(this.x, this.y, this.z, type, data);
        } else {
            boolean success = this.chunk.getHandle().world.setRawTypeIdAndData(this.x, this.y, this.z, type, data);
            if (success) {
                this.chunk.getHandle().world.notify(this.x, this.y, this.z);
            }
            return success;
        }
    }

    public @Nullable Material getType() {
        return Material.getMaterial(getTypeId());
    }

    public int getTypeId() {
        return this.chunk.getHandle().world.getTypeId(this.x, this.y, this.z); // Poseidon - use World::getTypeId
    }

    public byte getLightLevel() {
        return (byte) this.chunk.getHandle().world.getLightLevel(this.x, this.y, this.z);
    }

    public Block getFace(final BlockFace face) {
        return getRelative(face, 1);
    }

    public Block getFace(final BlockFace face, final int distance) {
        return getRelative(face, distance);
    }

    public Block getRelative(final int modX, final int modY, final int modZ) {
        return getWorld().getBlockAt(getX() + modX, getY() + modY, getZ() + modZ);
    }

    public Block getRelative(BlockFace face) {
        return getRelative(face, 1);
    }

    public Block getRelative(BlockFace face, int distance) {
        return getRelative(face.getModX() * distance, face.getModY() * distance, face.getModZ() * distance);
    }

    public @Nullable BlockFace getFace(final Block block) {
        BlockFace[] values = BlockFace.values();

        for (BlockFace face : values) {
            if ((this.getX() + face.getModX() == block.getX()) &&
                (this.getY() + face.getModY() == block.getY()) &&
                (this.getZ() + face.getModZ() == block.getZ())
            ) {
                return face;
            }
        }

        return null;
    }

    @Override
    public String toString() {
        return "CraftBlock{" + "chunk=" + this.chunk + "x=" + this.x + "y=" + this.y + "z=" + this.z + '}';
    }

    /**
     * Notch uses a 0-5 to mean DOWN, UP, EAST, WEST, NORTH, SOUTH
     * in that order all over. This method is convenience to convert for us.
     *
     * @return BlockFace the BlockFace represented by this number
     */
    public static BlockFace notchToBlockFace(int notch) {
        return switch (notch) {
            case 0 -> BlockFace.DOWN;
            case 1 -> BlockFace.UP;
            case 2 -> BlockFace.EAST;
            case 3 -> BlockFace.WEST;
            case 4 -> BlockFace.NORTH;
            case 5 -> BlockFace.SOUTH;
            default -> BlockFace.SELF;
        };
    }

    public static int blockFaceToNotch(BlockFace face) {
        return switch (face) {
            case DOWN -> 0;
            case UP -> 1;
            case EAST -> 2;
            case WEST -> 3;
            case NORTH -> 4;
            case SOUTH -> 5;
            default -> 7; // Good as anything here, but technically invalid
        };
    }

    public BlockState getState() {
        Material material = getType();

        return switch (material) {
            case SIGN, SIGN_POST, WALL_SIGN -> new CraftSign(this);
            case CHEST -> new CraftChest(this);
            case BURNING_FURNACE, FURNACE -> new CraftFurnace(this);
            case DISPENSER -> new CraftDispenser(this);
            case MOB_SPAWNER -> new CraftCreatureSpawner(this);
            case NOTE_BLOCK -> new CraftNoteBlock(this);
            default -> new CraftBlockState(this);
        };
    }

    public Biome getBiome() {
        return biomeBaseToBiome(this.chunk.getHandle().world.getWorldChunkManager().getBiome(this.x, this.z));
    }

    public static final Biome biomeBaseToBiome(BiomeBase base) {
        if (base == BiomeBase.RAINFOREST) {
            return Biome.RAINFOREST;
        } else if (base == BiomeBase.SWAMPLAND) {
            return Biome.SWAMPLAND;
        } else if (base == BiomeBase.SEASONAL_FOREST) {
            return Biome.SEASONAL_FOREST;
        } else if (base == BiomeBase.FOREST) {
            return Biome.FOREST;
        } else if (base == BiomeBase.SAVANNA) {
            return Biome.SAVANNA;
        } else if (base == BiomeBase.SHRUBLAND) {
            return Biome.SHRUBLAND;
        } else if (base == BiomeBase.TAIGA) {
            return Biome.TAIGA;
        } else if (base == BiomeBase.DESERT) {
            return Biome.DESERT;
        } else if (base == BiomeBase.PLAINS) {
            return Biome.PLAINS;
        } else if (base == BiomeBase.ICE_DESERT) {
            return Biome.ICE_DESERT;
        } else if (base == BiomeBase.TUNDRA) {
            return Biome.TUNDRA;
        } else if (base == BiomeBase.HELL) {
            return Biome.HELL;
        } else if (base == BiomeBase.SKY) {
            return Biome.SKY;
        }

        return null;
    }

    public double getTemperature() {
        return getWorld().getTemperature(this.x, this.z);
    }

    public double getHumidity() {
        return getWorld().getHumidity(this.x, this.z);
    }

    public boolean isBlockPowered() {
        return this.chunk.getHandle().world.isBlockPowered(this.x, this.y, this.z);
    }

    public boolean isBlockIndirectlyPowered() {
        return this.chunk.getHandle().world.isBlockIndirectlyPowered(this.x, this.y, this.z);
    }

    // Poseidon start
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CraftBlock other)) {
            return false;
        }

        return this.getWorld().equals(other.getWorld())
                && this.getX() == other.getX()
                && this.getY() == other.getY()
                && this.getZ() == other.getZ();
    }

    @Override
    public int hashCode() {
        int result = getWorld().hashCode();
        result = 31 * result + getX();
        result = 31 * result + getY();
        result = 31 * result + getZ();
        return result;
    }
    // Poseidon end

    public boolean isBlockFacePowered(BlockFace face) {
        return this.chunk.getHandle().world.isBlockFacePowered(this.x, this.y, this.z, blockFaceToNotch(face));
    }

    public boolean isBlockFaceIndirectlyPowered(BlockFace face) {
        return this.chunk.getHandle().world.isBlockFaceIndirectlyPowered(this.x, this.y, this.z, blockFaceToNotch(face));
    }

    public int getBlockPower(BlockFace face) {
        int power = 0;
        BlockRedstoneWire wire = (BlockRedstoneWire) net.minecraft.server.Block.REDSTONE_WIRE;
        net.minecraft.server.World world = this.chunk.getHandle().world;
        if ((face == BlockFace.DOWN || face == BlockFace.SELF) && world.isBlockFacePowered(this.x, this.y - 1, this.z, 0)) power = wire.getPower(world, this.x, this.y - 1, this.z, power);
        if ((face == BlockFace.UP || face == BlockFace.SELF) && world.isBlockFacePowered(this.x, this.y + 1, this.z, 1)) power = wire.getPower(world, this.x, this.y + 1, this.z, power);
        if ((face == BlockFace.EAST || face == BlockFace.SELF) && world.isBlockFacePowered(this.x, this.y, this.z - 1, 2)) power = wire.getPower(world, this.x, this.y, this.z - 1, power);
        if ((face == BlockFace.WEST || face == BlockFace.SELF) && world.isBlockFacePowered(this.x, this.y, this.z + 1, 3)) power = wire.getPower(world, this.x, this.y, this.z + 1, power);
        if ((face == BlockFace.NORTH || face == BlockFace.SELF) && world.isBlockFacePowered(this.x - 1, this.y, this.z, 4)) power = wire.getPower(world, this.x - 1, this.y, this.z, power);
        if ((face == BlockFace.SOUTH || face == BlockFace.SELF) && world.isBlockFacePowered(this.x + 1, this.y, this.z, 5)) power = wire.getPower(world, this.x + 1, this.y, this.z, power);
        return power > 0 ? power : (face == BlockFace.SELF ? isBlockIndirectlyPowered() : isBlockFaceIndirectlyPowered(face)) ? 15 : 0;
    }

    public int getBlockPower() {
        return getBlockPower(BlockFace.SELF);
    }

    public boolean isEmpty() {
        return getType() == Material.AIR;
    }

    public boolean isLiquid() {
        return (getType() == Material.WATER) || (getType() == Material.STATIONARY_WATER) || (getType() == Material.LAVA) || (getType() == Material.STATIONARY_LAVA);
    }

    public @Nullable PistonMoveReaction getPistonMoveReaction() {
        return PistonMoveReaction.getById(net.minecraft.server.Block.byId[this.getTypeId()].material.j());

    }

    // Poseidon start - backport Block#breakNaturally and Block#getDrops
    @Override
    public boolean breakNaturally() {
        return breakNaturally(null, false);
    }

    @Override
    public boolean breakNaturally(@Nullable ItemStack tool) {
        return breakNaturally(tool, false);
    }

    @Override
    public boolean breakNaturally(boolean triggerEffect) {
        return breakNaturally(null, triggerEffect);
    }

    @Override
    public boolean breakNaturally(@Nullable ItemStack tool, boolean triggerEffect) {
        net.minecraft.server.World world = this.chunk.getHandle().world;
        net.minecraft.server.Block block = net.minecraft.server.Block.byId[getTypeId()];
        if (block == null) {
            return false;
        }

        int data = getData();
        boolean harvestable = canHarvest(block, tool);
        // Must be computed before removing the block, as moving pistons need their tile entity
        Collection<ItemStack> drops = getDrops(tool);

        if (harvestable && triggerEffect) {
            if (block instanceof BlockFire) {
                world.e(Effect.EXTINGUISH.getId(), this.x, this.y, this.z, 0);
            } else {
                world.e(Effect.STEP_SOUND.getId(), this.x, this.y, this.z, block.id + data * 256);
            }
        }

        if (!world.setTypeId(this.x, this.y, this.z, 0)) {
            return false;
        }
        block.postBreak(world, this.x, this.y, this.z, data);

        if (!harvestable) {
            return false;
        }

        // TNT is already dropped or primed by postBreak
        if (!(block instanceof BlockTNT)) {
            for (ItemStack drop : drops) {
                getWorld().dropItemNaturally(getLocation(), drop);
            }
        }
        if (block instanceof BlockIce ice) {
            ice.turnIntoWater(world, this.x, this.y, this.z);
        }
        return true;
    }

    @Override
    public Collection<ItemStack> getDrops() {
        return getDrops(null);
    }

    @Override
    public Collection<ItemStack> getDrops(@Nullable ItemStack tool) {
        List<ItemStack> drops = new ArrayList<>();
        net.minecraft.server.Block block = net.minecraft.server.Block.byId[getTypeId()];
        if (block == null || !canHarvest(block, tool)) {
            return drops;
        }

        net.minecraft.server.ItemStack nmsTool = tool != null
                ? new net.minecraft.server.ItemStack(tool.getTypeId(), tool.getAmount(), tool.getDurability())
                : null;
        for (net.minecraft.server.ItemStack drop : block.getDrops(this.chunk.getHandle().world, this.x, this.y, this.z, getData(), nmsTool)) {
            drops.add(new ItemStack(drop.id, drop.count, (short) drop.damage));
        }
        return drops;
    }

    // Based on InventoryPlayer#b(Block)
    private static boolean canHarvest(net.minecraft.server.Block block, @Nullable ItemStack tool) {
        if (tool == null || block.material.i()) {
            return true;
        }

        int id = tool.getTypeId();
        Item item = id > 0 && id < Item.byId.length ? Item.byId[id] : null;
        return item != null && item.a(block);
    }
    // Poseidon end
}
