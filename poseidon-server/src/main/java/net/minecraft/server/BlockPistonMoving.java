package net.minecraft.server;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Random;

public class BlockPistonMoving extends BlockContainer {

    public BlockPistonMoving(int i) {
        super(i, Material.PISTON);
        this.c(-1.0F);
    }

    protected @Nullable TileEntity a_() {
        return null;
    }

    public void c(World world, int i, int j, int k) {}

    public void remove(World world, int i, int j, int k) {
        TileEntity tileentity = world.getTileEntity(i, j, k);

        if (tileentity instanceof TileEntityPiston tileentitypiston) {
            tileentitypiston.k();
        } else {
            super.remove(world, i, j, k);
        }
    }

    public boolean canPlace(World world, int i, int j, int k) {
        return false;
    }

    public boolean canPlace(World world, int i, int j, int k, int l) {
        return false;
    }

    public boolean a() {
        return false;
    }

    public boolean b() {
        return false;
    }

    public boolean interact(World world, int i, int j, int k, EntityHuman entityhuman) {
        if (!world.isStatic && world.getTileEntity(i, j, k) == null) {
            world.setTypeId(i, j, k, 0);
            return true;
        } else {
            return false;
        }
    }

    public int a(int i, Random random) {
        return 0;
    }

    public void dropNaturally(World world, int i, int j, int k, int l, float f) {
        if (!world.isStatic) {
            TileEntityPiston tileentitypiston = this.b(world, i, j, k);

            if (tileentitypiston != null) {
                Block.byId[tileentitypiston.a()].g(world, i, j, k, tileentitypiston.e());
            }
        }
    }

    // Poseidon start - backport Block#getDrops
    @Override
    public List<ItemStack> getDrops(World world, int i, int j, int k, int l, @Nullable ItemStack tool) {
        TileEntityPiston tileentitypiston = b(world, i, j, k);
        Block block = tileentitypiston != null ? Block.byId[tileentitypiston.a()] : null;

        return block != null ? block.getDrops(world, i, j, k, tileentitypiston.e(), tool) : List.of();
    }
    // Poseidon end

    public void doPhysics(World world, int i, int j, int k, int l) {
        if (!world.isStatic && world.getTileEntity(i, j, k) == null) {
            ;
        }
    }

    public static TileEntity a(int i, int j, int k, boolean flag, boolean flag1) {
        return new TileEntityPiston(i, j, k, flag, flag1);
    }

    public @Nullable AxisAlignedBB e(World world, int i, int j, int k) {
        TileEntityPiston tileentitypiston = this.b(world, i, j, k);

        if (tileentitypiston == null) {
            return null;
        } else {
            float f = tileentitypiston.a(0.0F);

            if (tileentitypiston.c()) {
                f = 1.0F - f;
            }

            return this.a(world, i, j, k, tileentitypiston.a(), f, tileentitypiston.d());
        }
    }

    public void a(IBlockAccess iblockaccess, int i, int j, int k) {
        TileEntityPiston tileentitypiston = this.b(iblockaccess, i, j, k);

        if (tileentitypiston != null) {
            Block block = Block.byId[tileentitypiston.a()];

            if (block == null || block == this) {
                return;
            }

            block.a(iblockaccess, i, j, k);
            float f = tileentitypiston.a(0.0F);

            if (tileentitypiston.c()) {
                f = 1.0F - f;
            }

            int l = tileentitypiston.d();

            this.minX = block.minX - (double) ((float) PistonBlockTextures.b[l] * f);
            this.minY = block.minY - (double) ((float) PistonBlockTextures.c[l] * f);
            this.minZ = block.minZ - (double) ((float) PistonBlockTextures.d[l] * f);
            this.maxX = block.maxX - (double) ((float) PistonBlockTextures.b[l] * f);
            this.maxY = block.maxY - (double) ((float) PistonBlockTextures.c[l] * f);
            this.maxZ = block.maxZ - (double) ((float) PistonBlockTextures.d[l] * f);
        }
    }

    public @Nullable AxisAlignedBB a(World world, int i, int j, int k, int l, float f, int i1) {
        if (l != 0 && l != this.id) {
            AxisAlignedBB axisalignedbb = Block.byId[l].e(world, i, j, k);

            if (axisalignedbb == null) {
                return null;
            } else {
                axisalignedbb.a -= (float) PistonBlockTextures.b[i1] * f;
                axisalignedbb.d -= (float) PistonBlockTextures.b[i1] * f;
                axisalignedbb.b -= (float) PistonBlockTextures.c[i1] * f;
                axisalignedbb.e -= (float) PistonBlockTextures.c[i1] * f;
                axisalignedbb.c -= (float) PistonBlockTextures.d[i1] * f;
                axisalignedbb.f -= (float) PistonBlockTextures.d[i1] * f;
                return axisalignedbb;
            }
        } else {
            return null;
        }
    }

    private @Nullable TileEntityPiston b(IBlockAccess iblockaccess, int i, int j, int k) {
        TileEntity tileentity = iblockaccess.getTileEntity(i, j, k);

        return tileentity instanceof TileEntityPiston tileentitypiston ? tileentitypiston : null;
    }
}
