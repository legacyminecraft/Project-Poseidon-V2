package org.bukkit.craftbukkit.entity;

import net.minecraft.server.EntityBoat;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.entity.Boat;

public class CraftBoat extends CraftVehicle implements Boat {
    protected EntityBoat boat;

    public CraftBoat(CraftServer server, EntityBoat entity) {
        super(server, entity);
        this.boat = entity;
    }

    public double getMaxSpeed() {
        return this.boat.maxSpeed;
    }

    public void setMaxSpeed(double speed) {
        if (speed >= 0D) {
            this.boat.maxSpeed = speed;
        }
    }

    @Override
    public String toString() {
        return "CraftBoat";
    }
}
