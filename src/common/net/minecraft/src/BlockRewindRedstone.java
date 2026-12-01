package net.minecraft.src;

final class BlockRewindRedstone extends Block {
    BlockRewindRedstone(int id, int texture) {
        super(id, texture, Material.iron);
    }

    @Override
    public boolean canProvidePower() {
        return true;
    }

    @Override
    public boolean isPoweringTo(IBlockAccess world, int x, int y, int z, int side) {
        return true;
    }
}
