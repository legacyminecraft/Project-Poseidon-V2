package net.minecraft.server;

import org.jspecify.annotations.Nullable;

public abstract class BlockContainer extends Block {

    protected BlockContainer(int i, Material material) {
        super(i, material);
        isTileEntity[i] = true;
    }

    protected BlockContainer(int i, int j, Material material) {
        super(i, j, material);
        isTileEntity[i] = true;
    }

    public void c(World world, int i, int j, int k) {
        super.c(world, i, j, k);
        world.setTileEntity(i, j, k, this.a_());
    }

    // Poseidon start - run on-place side effects after BlockPlaceEvent
    // Plugins may access the tile entity during the event
    public boolean defersOnPlace() {
        return false;
    }
    // Poseidon end

    public void remove(World world, int i, int j, int k) {
        super.remove(world, i, j, k);
        world.o(i, j, k);
    }

    protected abstract @Nullable TileEntity a_();
}
