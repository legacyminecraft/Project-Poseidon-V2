package com.legacyminecraft.poseidon.event.entity;

import org.bukkit.Location;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityEvent;

/**
 * Called when an entity is spawned into a world by a mob spawner.
 * <p>
 * If a Spawner Spawn event is cancelled, the entity will not spawn.
 * <p>
 * This is called before the {@link CreatureSpawnEvent} for the same entity, which still
 * fires with {@link CreatureSpawnEvent.SpawnReason#SPAWNER} if this event is not cancelled.
 */
public class SpawnerSpawnEvent extends EntityEvent implements Cancellable {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final CreatureSpawner spawner;

    private boolean cancelled;

    public SpawnerSpawnEvent(Entity spawnee, CreatureSpawner spawner) {
        super(Type.FIXED_EVENT, spawnee);
        this.spawner = spawner;
    }

    /**
     * Gets the mob spawner that is spawning the entity.
     *
     * @return The mob spawner that is spawning the entity
     */
    public CreatureSpawner getSpawner() {
        return this.spawner;
    }

    /**
     * Gets the location at which the entity is spawning.
     *
     * @return The location at which the entity is spawning
     */
    public Location getLocation() {
        return this.getEntity().getLocation();
    }

    @Override
    public boolean isCancelled() {
        return this.cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
