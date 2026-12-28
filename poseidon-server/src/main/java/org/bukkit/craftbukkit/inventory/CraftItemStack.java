package org.bukkit.craftbukkit.inventory;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

public class CraftItemStack extends ItemStack {
    protected net.minecraft.server.@Nullable ItemStack item;

    public CraftItemStack(net.minecraft.server.@Nullable ItemStack item) {
        super(
            item != null ? item.id: 0,
            item != null ? item.count : 0,
            (short)(item != null ? item.damage : 0)
        );
        this.item = item;
    }

    /* 'Overwritten' constructors from ItemStack, yay for Java sucking */
    public CraftItemStack(final int type) {
        this(type, 1); // Poseidon - 0 -> 1
    }

    public CraftItemStack(final Material type) {
        this(type, 1); // Poseidon - 0 -> 1
    }

    public CraftItemStack(final int type, final int amount) {
        this(type, amount, (byte) 0);
    }

    public CraftItemStack(final Material type, final int amount) {
        this(type.getId(), amount);
    }

    public CraftItemStack(final int type, final int amount, final short damage) {
        this(type, amount, damage, null);
    }

    public CraftItemStack(final Material type, final int amount, final short damage) {
        this(type.getId(), amount, damage);
    }

    public CraftItemStack(final Material type, final int amount, final short damage, final @Nullable Byte data) {
        this(type.getId(), amount, damage, data);
    }

    public CraftItemStack(int type, int amount, short damage, @Nullable Byte data) {
        this(new net.minecraft.server.ItemStack(type, amount, data != null ? data : damage));
    }

    /*
     * Unsure if we have to sync before each of these calls the values in 'item'
     * are all public.
     */

    @Override
    public @Nullable Material getType() {
        super.setTypeId(this.item != null ? this.item.id : 0); // sync, needed?
        return super.getType();
    }

    @Override
    public int getTypeId() {
        super.setTypeId(this.item != null ? this.item.id : 0); // sync, needed?
        return this.item != null ? this.item.id : 0;
    }

    @Override
    public void setTypeId(int type) {
        if (type == 0) {
            super.setTypeId(0);
            super.setAmount(0);
            this.item = null;
        } else {
            if (this.item == null) {
                this.item = new net.minecraft.server.ItemStack(type, 1, 0);
                super.setAmount(1);
            } else {
                this.item.id = type;
                super.setTypeId(this.item.id);
            }
        }
    }

    @Override
    public int getAmount() {
        super.setAmount(this.item != null ? this.item.count : 0); // sync, needed?
        return (this.item != null ? this.item.count : 0);
    }

    @Override
    public void setAmount(int amount) {
        if (amount == 0) {
            super.setTypeId(0);
            super.setAmount(0);
            this.item = null;
        } else {
            super.setAmount(amount);
            this.item.count = amount;
        }
    }

    @Override
    public void setDurability(final short durability) {
        // Ignore damage if item is null
        if (this.item != null) {
            super.setDurability(durability);
            this.item.damage = durability;
        }
    }

    @Override
    public short getDurability() {
        if (this.item != null) {
            super.setDurability((short) this.item.damage); // sync, needed?
            return (short) this.item.damage;
        } else {
            return -1;
        }
    }

    @Override
    public int getMaxStackSize() {
        return this.item.getItem().getMaxStackSize();
    }
}
