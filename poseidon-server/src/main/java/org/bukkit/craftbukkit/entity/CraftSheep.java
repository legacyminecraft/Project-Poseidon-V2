package org.bukkit.craftbukkit.entity;

import net.minecraft.server.EntitySheep;
import org.bukkit.DyeColor;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.entity.Sheep;
import org.jspecify.annotations.Nullable;

public class CraftSheep extends CraftAnimals implements Sheep {
    public CraftSheep(CraftServer server, EntitySheep entity) {
        super(server, entity);
    }

    @Override
    public EntitySheep getHandle() {
        return (EntitySheep) this.entity;
    }

    @Override
    public String toString() {
        return "CraftSheep";
    }

    public @Nullable DyeColor getColor() {
        return DyeColor.getByData((byte) getHandle().getColor());
    }

    public void setColor(DyeColor color) {
        getHandle().setColor(color.getData());
    }

    public boolean isSheared() {
        return getHandle().isSheared();
    }

    public void setSheared(boolean flag) {
        getHandle().setSheared(flag);
    }

}
