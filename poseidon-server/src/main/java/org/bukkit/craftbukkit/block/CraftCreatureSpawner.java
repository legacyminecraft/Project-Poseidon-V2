package org.bukkit.craftbukkit.block;

import net.minecraft.server.TileEntityMobSpawner;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.CreatureType;
import org.bukkit.persistence.PersistentDataContainer;
import org.jspecify.annotations.Nullable;

public class CraftCreatureSpawner extends CraftBlockState implements CreatureSpawner {
    private final CraftWorld world;
    private final TileEntityMobSpawner spawner;

    public CraftCreatureSpawner(final Block block) {
        super(block);

        this.world = (CraftWorld) block.getWorld();
        this.spawner = (TileEntityMobSpawner) this.world.getTileEntityAt(getX(), getY(), getZ());
    }

    public @Nullable CreatureType getCreatureType() {
        return CreatureType.fromName(this.spawner.mobName);
    }

    public void setCreatureType(CreatureType creatureType) {
        this.spawner.mobName = creatureType.getName();
    }

    public String getCreatureTypeId() {
        return this.spawner.mobName;
    }

    public void setCreatureTypeId(String creatureType) {
        // Verify input
        CreatureType type = CreatureType.fromName(creatureType);
        if (type == null) {
            return;
        }
        this.spawner.mobName = type.getName();
    }

    public int getDelay() {
        return this.spawner.spawnDelay;
    }

    public void setDelay(int delay) {
        this.spawner.spawnDelay = delay;
    }

    // Poseidon start - PersistentDataContainer API
    @Override
    public PersistentDataContainer getPersistentDataContainer() {
        return this.spawner.container;
    }
    // Poseidon end
}
