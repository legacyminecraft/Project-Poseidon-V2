package net.minecraft.server;

import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.block.BlockPlaceEvent;

public class ItemBed extends Item {

    public ItemBed(int i) {
        super(i);
    }

    public boolean a(ItemStack itemstack, EntityHuman entityhuman, World world, int i, int j, int k, int l) {
        if (l != 1) {
            return false;
        } else {
            int clickedX = i, clickedY = j, clickedZ = k; // CraftBukkit

            ++j;
            BlockBed blockbed = (BlockBed) Block.BED;
            int i1 = MathHelper.floor((double) (entityhuman.yaw * 4.0F / 360.0F) + 0.5D) & 3;
            byte b0 = 0;
            byte b1 = 0;

            if (i1 == 0) {
                b1 = 1;
            }

            if (i1 == 1) {
                b0 = -1;
            }

            if (i1 == 2) {
                b1 = -1;
            }

            if (i1 == 3) {
                b0 = 1;
            }

            if (world.isEmpty(i, j, k) && world.isEmpty(i + b0, j, k + b1) && world.e(i, j - 1, k) && world.e(i + b0, j - 1, k + b1)) {
                CraftBlockState blockState = CraftBlockState.getBlockState(world, i, j, k); // CraftBukkit

                // Poseidon start - run on-place side effects after BlockPlaceEvent
                CraftBlockState headState = CraftBlockState.getBlockState(world, i + b0, j, k + b1);
                world.placeBlock(i, j, k, blockbed.id, i1);
                world.placeBlock(i + b0, j, k + b1, blockbed.id, i1 + 8);
                // Poseidon end

                // CraftBukkit start - bed
                BlockPlaceEvent event = CraftEventFactory.callBlockPlaceEvent(world, entityhuman, blockState, clickedX, clickedY, clickedZ, blockbed);

                if (event.isCancelled() || !event.canBuild()) {
                    // Poseidon start - run on-place side effects after BlockPlaceEvent
                    world.undoPlaceBlock(headState);
                    world.undoPlaceBlock(blockState);
                    // Poseidon end
                    return false;
                }
                // CraftBukkit end

                // Poseidon start - run on-place side effects after BlockPlaceEvent
                world.finishPlaceBlock(i, j, k, blockbed.id);
                world.finishPlaceBlock(i + b0, j, k + b1, blockbed.id);
                world.update(i, j, k, blockbed.id);
                world.update(i + b0, j, k + b1, blockbed.id);
                // Poseidon end
                --itemstack.count;
                return true;
            } else {
                return false;
            }
        }
    }
}
