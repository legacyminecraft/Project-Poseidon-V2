package net.minecraft.server;

import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.block.BlockPlaceEvent;

public class ItemDoor extends Item {

    private Material a;

    public ItemDoor(int i, Material material) {
        super(i);
        this.a = material;
        this.maxStackSize = 1;
    }

    public boolean a(ItemStack itemstack, EntityHuman entityhuman, World world, int i, int j, int k, int l) {
        if (l != 1) {
            return false;
        } else {
            ++j;
            Block block;

            if (this.a == Material.WOOD) {
                block = Block.WOODEN_DOOR;
            } else {
                block = Block.IRON_DOOR_BLOCK;
            }

            if (!block.canPlace(world, i, j, k)) {
                return false;
            } else {
                int i1 = MathHelper.floor((double) ((entityhuman.yaw + 180.0F) * 4.0F / 360.0F) - 0.5D) & 3;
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

                int j1 = (world.e(i - b0, j, k - b1) ? 1 : 0) + (world.e(i - b0, j + 1, k - b1) ? 1 : 0);
                int k1 = (world.e(i + b0, j, k + b1) ? 1 : 0) + (world.e(i + b0, j + 1, k + b1) ? 1 : 0);
                boolean flag = world.getTypeId(i - b0, j, k - b1) == block.id || world.getTypeId(i - b0, j + 1, k - b1) == block.id;
                boolean flag1 = world.getTypeId(i + b0, j, k + b1) == block.id || world.getTypeId(i + b0, j + 1, k + b1) == block.id;
                boolean flag2 = false;

                if (flag && !flag1) {
                    flag2 = true;
                } else if (k1 > j1) {
                    flag2 = true;
                }

                if (flag2) {
                    i1 = i1 - 1 & 3;
                    i1 += 4;
                }

                CraftBlockState blockState = CraftBlockState.getBlockState(world, i, j, k); // CraftBukkit
                // Poseidon start - run on-place side effects after BlockPlaceEvent
                CraftBlockState upperState = CraftBlockState.getBlockState(world, i, j + 1, k);
                world.placeBlock(i, j, k, block.id, i1);
                world.placeBlock(i, j + 1, k, block.id, i1 + 8);
                // Poseidon end

                // CraftBukkit start
                BlockPlaceEvent event = CraftEventFactory.callBlockPlaceEvent(world, entityhuman, blockState, i, j, k, block);

                if (event.isCancelled() || !event.canBuild()) {
                    // Poseidon start - run on-place side effects after BlockPlaceEvent
                    world.undoPlaceBlock(upperState);
                    world.undoPlaceBlock(blockState);
                    // Poseidon end
                    return false;
                }
                // CraftBukkit end

                // Poseidon start - run on-place side effects after BlockPlaceEvent
                world.finishPlaceBlock(i, j, k, block.id);
                world.finishPlaceBlock(i, j + 1, k, block.id);
                world.update(i, j, k, block.id);
                world.update(i, j + 1, k, block.id);
                // Poseidon end
                --itemstack.count;
                return true;
            }
        }
    }
}
