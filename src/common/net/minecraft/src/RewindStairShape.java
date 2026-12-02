package net.minecraft.src;

final class RewindStairShape {
    static final int UPPER = 4;
    private static final int BASE = 15;
    private static final int[] X_OFFSET = {1, -1, 0, 0};
    private static final int[] Z_OFFSET = {0, 0, 1, -1};
    private static final int[] YAW_TO_FACING = {2, 1, 3, 0};
    private static final int[] HALF_MASK = {10, 5, 12, 3};
    // Each mask describes the four quarter-blocks in the step, above or below the full slab.
    private static final int[][] PARTS = {
        {}, {BASE, 1}, {BASE, 2}, {BASE, 3}, {BASE, 4}, {BASE, 5}, {}, {BASE, 3, 4},
        {BASE, 8}, {}, {BASE, 10}, {BASE, 3, 8}, {BASE, 12}, {BASE, 12, 1}, {BASE, 12, 2}
    };

    private RewindStairShape() {
    }

    static int facing(EntityLiving entity) {
        return YAW_TO_FACING[MathHelper.floor_double(entity.rotationYaw * 4.0D / 360.0D + 0.5D) & 3];
    }

    static int[] parts(IBlockAccess world, int x, int y, int z, int metadata) {
        int facing = metadata & 3;
        int half = metadata & UPPER;
        int step = HALF_MASK[facing];
        int front = neighbor(world, x, y, z, facing, half);
        if(front >= 0 && (front & 2) != (facing & 2) && neighbor(world, x, y, z, front ^ 1, half) != facing) {
            return PARTS[step & HALF_MASK[front]];
        }
        int back = neighbor(world, x, y, z, facing ^ 1, half);
        if(back >= 0 && (back & 2) != (facing & 2) && neighbor(world, x, y, z, back, half) != facing) {
            return PARTS[step | HALF_MASK[back]];
        }
        return PARTS[step];
    }

    private static int neighbor(IBlockAccess world, int x, int y, int z, int direction, int half) {
        x += X_OFFSET[direction];
        z += Z_OFFSET[direction];
        if(!(Block.blocksList[world.getBlockId(x, y, z)] instanceof BlockStairs)) {
            return -1;
        }
        int metadata = world.getBlockMetadata(x, y, z);
        return (metadata & UPPER) == half ? metadata & 3 : -1;
    }

    static void setBounds(Block block, int metadata, int mask) {
        boolean top = ((metadata & UPPER) != 0) == (mask == BASE);
        block.setBlockBounds((mask & 5) == 0 ? 0.5F : 0.0F, top ? 0.5F : 0.0F,
                (mask & 3) == 0 ? 0.5F : 0.0F, (mask & 10) == 0 ? 0.5F : 1.0F,
                top ? 1.0F : 0.5F, (mask & 12) == 0 ? 0.5F : 1.0F);
    }
}
