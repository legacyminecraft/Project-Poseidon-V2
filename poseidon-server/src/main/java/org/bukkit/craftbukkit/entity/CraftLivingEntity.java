package org.bukkit.craftbukkit.entity;

import net.minecraft.server.EntityArrow;
import net.minecraft.server.EntityEgg;
import net.minecraft.server.EntityLiving;
import net.minecraft.server.EntityPlayer;
import net.minecraft.server.EntitySnowball;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Egg;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.Vehicle;
import org.bukkit.util.BlockIterator;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;

public class CraftLivingEntity extends CraftEntity implements LivingEntity {
    public CraftLivingEntity(final CraftServer server, final EntityLiving entity) {
        super(server, entity);
    }

    public int getHealth() {
        return getHandle().health;
    }

    public void setHealth(int health) {
        if ((health < 0) || (health > 200)) {
            throw new IllegalArgumentException("Health must be between 0 and 200");
        }

        // Poseidon start - set health before calling die, don't kill dead players again
        int previousHealth = getHandle().health;
        getHandle().health = health;

        if (this.entity instanceof EntityPlayer entityplayer && health == 0 && previousHealth > 0) {
            entityplayer.die(null);
        }
        // Poseidon end
    }

    @Override
    public EntityLiving getHandle() {
        return (EntityLiving) this.entity;
    }

    public void setHandle(final EntityLiving entity) {
        super.setHandle(entity);
        this.entity = entity;
    }

    @Override
    public String toString() {
        return "CraftLivingEntity{" + "id=" + getEntityId() + '}';
    }

    public Egg throwEgg() {
        net.minecraft.server.World world = ((CraftWorld) getWorld()).getHandle();
        EntityEgg egg = new EntityEgg(world, getHandle());

        world.addEntity(egg);
        return (Egg) egg.getBukkitEntity();
    }

    public Snowball throwSnowball() {
        net.minecraft.server.World world = ((CraftWorld) getWorld()).getHandle();
        EntitySnowball snowball = new EntitySnowball(world, getHandle());

        world.addEntity(snowball);
        return (Snowball) snowball.getBukkitEntity();
    }

    public double getEyeHeight() {
        return 1.0D;
    }

    public double getEyeHeight(boolean ignoreSneaking) {
        return getEyeHeight();
    }

    private List<Block> getLineOfSight(@Nullable HashSet<Byte> transparent, int maxDistance, int maxLength) {
        if (maxDistance > 120) {
            maxDistance = 120;
        }
        ArrayList<Block> blocks = new ArrayList<>();
        Iterator<Block> itr = new BlockIterator(this, maxDistance);
        while (itr.hasNext()) {
            Block block = itr.next();
            blocks.add(block);
            if (maxLength != 0 && blocks.size() > maxLength) {
                blocks.remove(0);
            }
            int id = block.getTypeId();
            if (transparent == null) {
                if (id != 0) {
                    break;
                }
            } else {
                if (!transparent.contains((byte) id)) {
                    break;
                }
            }
        }
        return blocks;
    }

    public List<Block> getLineOfSight(@Nullable HashSet<Byte> transparent, int maxDistance) {
        return getLineOfSight(transparent, maxDistance, 0);
    }

    public @Nullable Block getTargetBlock(@Nullable HashSet<Byte> transparent, int maxDistance) {
        List<Block> blocks = getLineOfSight(transparent, maxDistance, 1);
        return blocks.get(0);
    }

    public List<Block> getLastTwoTargetBlocks(@Nullable HashSet<Byte> transparent, int maxDistance) {
        return getLineOfSight(transparent, maxDistance, 2);
    }

    public Arrow shootArrow() {
        net.minecraft.server.World world = ((CraftWorld) getWorld()).getHandle();
        EntityArrow arrow = new EntityArrow(world, getHandle());

        world.addEntity(arrow);
        return (Arrow) arrow.getBukkitEntity();
    }

    public boolean isInsideVehicle() {
        return getHandle().vehicle != null;
    }

    public boolean leaveVehicle() {
        if (getHandle().vehicle == null) {
            return false;
        }

        getHandle().setPassengerOf(null);
        return true;
    }

    public @Nullable Vehicle getVehicle() {
        if (getHandle().vehicle == null) {
            return null;
        }

        org.bukkit.entity.Entity vehicle = (getHandle().vehicle.getBukkitEntity());
        if (vehicle instanceof Vehicle) {
            return (Vehicle) vehicle;
        }

        return null;
    }

    public int getRemainingAir() {
        return getHandle().airTicks;
    }

    public void setRemainingAir(int ticks) {
        getHandle().airTicks = ticks;
    }

    public int getMaximumAir() {
        return getHandle().maxAirTicks;
    }

    public void setMaximumAir(int ticks) {
        getHandle().maxAirTicks = ticks;
    }

    public void damage(int amount) {
        this.entity.damageEntity(null, amount);
    }

    public void damage(int amount, org.bukkit.entity.Entity source) {
        this.entity.damageEntity(((CraftEntity) source).getHandle(), amount);
    }

    public Location getEyeLocation() {
        Location loc = getLocation();
        loc.setY(loc.getY() + getEyeHeight());
        return loc;
    }

    public int getMaximumNoDamageTicks() {
        return getHandle().maxNoDamageTicks;
    }

    public void setMaximumNoDamageTicks(int ticks) {
        getHandle().maxNoDamageTicks = ticks;
    }

    public int getLastDamage() {
        return getHandle().lastDamage;
    }

    public void setLastDamage(int damage) {
        getHandle().lastDamage = damage;
    }

    public int getNoDamageTicks() {
        return getHandle().noDamageTicks;
    }

    public void setNoDamageTicks(int ticks) {
        getHandle().noDamageTicks = ticks;
    }
}
