package net.minecraft.src;

final class BlockRewindRedstone extends Block {
    BlockRewindRedstone(int id, int texture) {
        super(id, texture, Material.iron);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        notifyPowerChange(world, x, y, z);
    }

    @Override
    public void onBlockRemoval(World world, int x, int y, int z) {
        if(world.getBlockId(x, y, z) != this.blockID) {
            notifyPowerChange(world, x, y, z);
        }
    }

    private void notifyPowerChange(World world, int x, int y, int z) {
        world.notifyBlocksOfNeighborChange(x, y, z, this.blockID);
        // Also recheck devices that read power around the block above them, such as pistons.
        world.notifyBlocksOfNeighborChange(x, y - 1, z, this.blockID);
        world.notifyBlocksOfNeighborChange(x - 1, y, z, this.blockID);
        world.notifyBlocksOfNeighborChange(x + 1, y, z, this.blockID);
        world.notifyBlocksOfNeighborChange(x, y, z - 1, this.blockID);
        world.notifyBlocksOfNeighborChange(x, y, z + 1, this.blockID);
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
