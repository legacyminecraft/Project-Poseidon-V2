package org.bukkit.craftbukkit.block;

import net.minecraft.server.TileEntityFurnace;
import org.bukkit.block.Block;
import org.bukkit.block.Furnace;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.inventory.CraftInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.persistence.PersistentDataContainer;

public class CraftFurnace extends CraftBlockState implements Furnace {
    private final CraftWorld world;
    private final TileEntityFurnace furnace;

    public CraftFurnace(final Block block) {
        super(block);

        this.world = (CraftWorld) block.getWorld();
        this.furnace = (TileEntityFurnace) this.world.getTileEntityAt(getX(), getY(), getZ());
    }

    public Inventory getInventory() {
        return new CraftInventory(this.furnace);
    }

    @Override
    public boolean update(boolean force) {
        boolean result = super.update(force);

        if (result) {
            this.furnace.update();
        }

        return result;
    }

    public short getBurnTime() {
        return (short) this.furnace.burnTime;
    }

    public void setBurnTime(short burnTime) {
        this.furnace.burnTime = burnTime;
    }

    public short getCookTime() {
        return (short) this.furnace.cookTime;
    }

    public void setCookTime(short cookTime) {
        this.furnace.cookTime = cookTime;
    }

    // Poseidon start - PersistentDataContainer API
    @Override
    public PersistentDataContainer getPersistentDataContainer() {
        return this.furnace.container;
    }
    // Poseidon end
}
