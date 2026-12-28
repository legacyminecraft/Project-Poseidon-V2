package org.bukkit.event.vehicle;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Vehicle;
import org.bukkit.event.Cancellable;

/**
 * Raised when a vehicle collides with an entity.
 *
 * @author sk89q
 */
public class VehicleEntityCollisionEvent extends VehicleCollisionEvent implements Cancellable {

    private Entity entity;
    private boolean cancelled = false;
    private boolean cancelledPickup = false;
    private boolean cancelledCollision = false;

    public VehicleEntityCollisionEvent(Vehicle vehicle, Entity entity) {
        super(Type.VEHICLE_COLLISION_ENTITY, vehicle);
        this.entity = entity;
    }

    public Entity getEntity() {
        return this.entity;
    }

    public boolean isPickupCancelled() {
        return this.cancelledPickup;
    }

    public void setPickupCancelled(boolean cancel) {
        this.cancelledPickup = cancel;
    }

    public boolean isCollisionCancelled() {
        return this.cancelledCollision;
    }

    public void setCollisionCancelled(boolean cancel) {
        this.cancelledCollision = cancel;
    }

    public boolean isCancelled() {
        return this.cancelled;
    }

    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }
}
