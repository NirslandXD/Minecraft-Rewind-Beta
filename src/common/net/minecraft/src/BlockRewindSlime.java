package net.minecraft.src;

final class BlockRewindSlime extends BlockBreakable {
    BlockRewindSlime(int id, int texture) {
        super(id, texture, Material.ice, false);
        this.setLightOpacity(0);
    }

    public int getRenderBlockPass() {
        return 1;
    }

    static boolean canBounce(Entity entity) {
        if(entity.isSneaking()) {
            return false;
        }
        int x = MathHelper.floor_double(entity.posX);
        int y = MathHelper.floor_double(entity.boundingBox.minY - 0.001D);
        int z = MathHelper.floor_double(entity.posZ);
        return entity.worldObj.getBlockId(x, y, z) == Block.rewindSlimeBlock.blockID;
    }
}
