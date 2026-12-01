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
        return !entity.isSneaking() && isOnSlime(entity);
    }

    static void slowWalking(Entity entity) {
        double verticalSpeed = Math.abs(entity.motionY);
        if(!entity.onGround || verticalSpeed >= 0.1D || (entity.motionX == 0.0D && entity.motionZ == 0.0D)
                || entity.isSneaking()
                || entity.ridingEntity != null || (entity instanceof EntityPlayer && ((EntityPlayer)entity).rewindIsFlying())
                || !isOnSlime(entity)) {
            return;
        }
        double drag = 0.4D + verticalSpeed * 0.2D;
        entity.motionX *= drag;
        entity.motionZ *= drag;
    }

    private static boolean isOnSlime(Entity entity) {
        int x = MathHelper.floor_double(entity.posX);
        int y = MathHelper.floor_double(entity.boundingBox.minY - 0.001D);
        int z = MathHelper.floor_double(entity.posZ);
        return entity.worldObj.getBlockId(x, y, z) == Block.rewindSlimeBlock.blockID;
    }
}
