package org.bukkit.craftbukkit.entity;

import net.minecraft.server.EntityMinecart;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.entity.Minecart;
import org.bukkit.util.Vector;

public class CraftMinecart extends CraftVehicle implements Minecart {
    /**
     * Stores the minecart type id, which is used by Minecraft to differentiate
     * minecart types. Here we use subclasses.
     */
    public enum Type {
        Minecart(0),
        StorageMinecart(1),
        PoweredMinecart(2);

        private final int id;

        Type(int id) {
            this.id = id;
        }

        public int getId() {
            return this.id;
        }
    }

    protected EntityMinecart minecart;

    public CraftMinecart(CraftServer server, EntityMinecart entity) {
        super(server, entity);
        this.minecart = entity;
    }

    public void setDamage(int damage) {
        this.minecart.damage = damage;
    }

    public int getDamage() {
        return this.minecart.damage;
    }

    public double getMaxSpeed() {
        return this.minecart.maxSpeed;
    }

    public void setMaxSpeed(double speed) {
        if (speed >= 0D) {
            this.minecart.maxSpeed = speed;
        }
    }

    public boolean isSlowWhenEmpty() {
        return this.minecart.slowWhenEmpty;
    }

    public void setSlowWhenEmpty(boolean slow) {
        this.minecart.slowWhenEmpty = slow;
    }

    public Vector getFlyingVelocityMod() {
        return new Vector(this.minecart.flyingX, this.minecart.flyingY, this.minecart.flyingZ);
    }

    public void setFlyingVelocityMod(Vector flying) {
        this.minecart.flyingX = flying.getX();
        this.minecart.flyingY = flying.getY();
        this.minecart.flyingZ = flying.getZ();
    }

    public Vector getDerailedVelocityMod() {
        return new Vector(this.minecart.derailedX, this.minecart.derailedY, this.minecart.derailedZ);
    }

    public void setDerailedVelocityMod(Vector derailed) {
        this.minecart.derailedX = derailed.getX();
        this.minecart.derailedY = derailed.getY();
        this.minecart.derailedZ = derailed.getZ();
    }

    @Override
    public String toString() {
        return "CraftMinecart";
    }

}
