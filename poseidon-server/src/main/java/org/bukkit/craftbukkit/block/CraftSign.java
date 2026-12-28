package org.bukkit.craftbukkit.block;

import net.minecraft.server.TileEntitySign;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.persistence.PersistentDataContainer;

public class CraftSign extends CraftBlockState implements Sign {
    private final CraftWorld world;
    private final TileEntitySign sign;

    public CraftSign(final Block block) {
        super(block);

        this.world = (CraftWorld) block.getWorld();
        this.sign = (TileEntitySign) this.world.getTileEntityAt(getX(), getY(), getZ());
    }

    public String[] getLines() {
        return this.sign.lines;
    }

    public String getLine(int index) throws IndexOutOfBoundsException {
        return this.sign.lines[index];
    }

    public void setLine(int index, String line) throws IndexOutOfBoundsException {
        this.sign.lines[index] = line;
    }

    @Override
    public boolean update(boolean force) {
        boolean result = super.update(force);

        if (result) {
            this.sign.update();
        }

        return result;
    }

    // Poseidon start - PersistentDataContainer API
    @Override
    public PersistentDataContainer getPersistentDataContainer() {
        return this.sign.container;
    }
    // Poseidon end
}
