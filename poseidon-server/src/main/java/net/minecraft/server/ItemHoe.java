package net.minecraft.server;

import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.bukkit.event.block.BlockPlaceEvent;

public class ItemHoe extends Item {

    public ItemHoe(int i, EnumToolMaterial enumtoolmaterial) {
        super(i);
        this.maxStackSize = 1;
        this.d(enumtoolmaterial.a());
    }

    public boolean a(ItemStack itemstack, EntityHuman entityhuman, World world, int i, int j, int k, int l) {
        int i1 = world.getTypeId(i, j, k);
        int j1 = world.getTypeId(i, j + 1, k);

        if ((l == 0 || j1 != 0 || i1 != Block.GRASS.id) && i1 != Block.DIRT.id) {
            return false;
        } else {
            Block block = Block.SOIL;

            world.makeSound((float) i + 0.5F, (float) j + 0.5F, (float) k + 0.5F, block.stepSound.getName(), (block.stepSound.getVolume1() + 1.0F) / 2.0F, block.stepSound.getVolume2() * 0.8F);
            if (!world.isStatic) {
                CraftBlockState blockState = CraftBlockState.getBlockState(world, i, j, k); // CraftBukkit

                world.placeBlock(i, j, k, block.id, 0); // Poseidon - run on-place side effects after BlockPlaceEvent

                // CraftBukkit start - Hoes - blockface -1 for 'SELF'
                BlockPlaceEvent event = CraftEventFactory.callBlockPlaceEvent(world, entityhuman, blockState, i, j, k, block);

                if (event.isCancelled() || !event.canBuild()) {
                    world.undoPlaceBlock(blockState); // Poseidon - run on-place side effects after BlockPlaceEvent
                    return false;
                }

                // Poseidon start - run on-place side effects after BlockPlaceEvent
                world.finishPlaceBlock(i, j, k, block.id);
                world.update(i, j, k, block.id);
                // Poseidon end
                // CraftBukkit end

                itemstack.damage(1, entityhuman);
            }

            return true;
        }
    }
}
