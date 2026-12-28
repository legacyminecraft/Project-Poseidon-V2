package net.minecraft.server;

import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.block.BlockPlaceEvent;

public class ItemSeeds extends Item {

    private int id;

    public ItemSeeds(int i, int j) {
        super(i);
        this.id = j;
    }

    public boolean a(ItemStack itemstack, EntityHuman entityhuman, World world, int i, int j, int k, int l) {
        if (l != 1) {
            return false;
        } else {
            int i1 = world.getTypeId(i, j, k);

            if (i1 == Block.SOIL.id && world.isEmpty(i, j + 1, k)) {
                CraftBlockState blockState = CraftBlockState.getBlockState(world, i, j + 1, k); // CraftBukkit

                world.placeBlock(i, j + 1, k, this.id, 0); // Poseidon - run on-place side effects after BlockPlaceEvent

                // CraftBukkit start - seeds
                BlockPlaceEvent event = CraftEventFactory.callBlockPlaceEvent(world, entityhuman, blockState, i, j, k, this.id);

                if (event.isCancelled() || !event.canBuild()) {
                    world.undoPlaceBlock(blockState); // Poseidon - run on-place side effects after BlockPlaceEvent
                    return false;
                }

                // Poseidon start - run on-place side effects after BlockPlaceEvent
                world.finishPlaceBlock(i, j + 1, k, this.id);
                world.update(i, j + 1, k, this.id);
                // Poseidon end
                // CraftBukkit end

                --itemstack.count;
                return true;
            } else {
                return false;
            }
        }
    }
}
