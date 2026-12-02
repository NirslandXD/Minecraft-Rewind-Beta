package net.minecraft.src;

final class RewindPlacement {
    private static final int UPPER_SIDE_FLAG = 8;
    private static final int[] X_OFFSET = {0, 0, 0, 0, -1, 1};
    private static final int[] Y_OFFSET = {-1, 1, 0, 0, 0, 0};
    private static final int[] Z_OFFSET = {0, 0, -1, 1, 0, 0};

    private RewindPlacement() {
    }

    static boolean hasUpperSideFlag(int side) {
        return side >= 10 && side <= 13;
    }

    static int encodeSide(int side, boolean upper) {
        return upper && side >= 2 && side <= 5 ? side | UPPER_SIDE_FLAG : side;
    }

    static int decodeSide(int side) {
        return side & ~UPPER_SIDE_FLAG;
    }

    static boolean isShapeItem(ItemStack stack) {
        return stack != null && stack.itemID > 0 && stack.itemID < Block.blocksList.length
                && (stack.itemID == Block.stairSingle.blockID || Block.blocksList[stack.itemID] instanceof BlockStairs);
    }

    static boolean use(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, boolean upper) {
        if(stack == null) {
            return false;
        }
        return isShapeItem(stack) ? place(stack, player, world, x, y, z, side, upper)
                : stack.useItem(player, world, x, y, z, side);
    }

    static boolean place(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, boolean upper) {
        if(stack.stackSize <= 0 || side < 0 || side > 5) {
            return false;
        }
        Block block = Block.blocksList[stack.itemID];
        boolean slab = block == Block.stairSingle;
        int variant = slab ? BlockStep.validSlabVariant(stack.getItemDamage()) : 0;
        if(slab && matchingSlab(world, x, y, z, variant)
                && hitsEmptyHalf(world.getBlockMetadata(x, y, z), side, upper)) {
            return mergeSlabs(stack, player, world, x, y, z, variant);
        }
        if(world.getBlockId(x, y, z) != Block.snow.blockID) {
            x += X_OFFSET[side];
            y += Y_OFFSET[side];
            z += Z_OFFSET[side];
        }
        if(y < 0 || y >= 127) {
            return false;
        }
        if(slab && matchingSlab(world, x, y, z, variant)) {
            return mergeSlabs(stack, player, world, x, y, z, variant);
        }
        boolean top = side == 0 || side >= 2 && upper;
        int metadata = slab ? variant | (top ? BlockStep.UPPER : 0)
                : RewindStairShape.facing(player) | (top ? RewindStairShape.UPPER : 0);
        if(!world.canBlockBePlacedAt(block.blockID, x, y, z, true, side)
                || !shapeIsClear(block, player, world, x, y, z, metadata)
                || !world.setBlockAndMetadataWithNotify(x, y, z, block.blockID, metadata)) {
            return false;
        }
        block.onBlockPlaced(world, x, y, z, side);
        block.onBlockPlacedBy(world, x, y, z, player);
        finish(stack, world, x, y, z, block);
        return true;
    }

    private static boolean matchingSlab(World world, int x, int y, int z, int variant) {
        return world.getBlockId(x, y, z) == Block.stairSingle.blockID
                && BlockStep.slabVariant(world.getBlockMetadata(x, y, z)) == variant;
    }

    private static boolean hitsEmptyHalf(int metadata, int side, boolean upper) {
        boolean top = (metadata & BlockStep.UPPER) != 0;
        return side == (top ? 0 : 1) || side >= 2 && top != upper;
    }

    private static boolean mergeSlabs(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int variant) {
        if(y < 0 || y >= 127 || !boxIsClear(player, world, AxisAlignedBB.getBoundingBoxFromPool(x, y, z, x + 1, y + 1, z + 1))
                || !world.setBlockAndMetadataWithNotify(x, y, z, Block.stairDouble.blockID, variant)) {
            return false;
        }
        finish(stack, world, x, y, z, Block.stairDouble);
        return true;
    }

    private static boolean shapeIsClear(Block block, EntityPlayer player, World world, int x, int y, int z, int metadata) {
        if(block == Block.stairSingle) {
            boolean top = (metadata & BlockStep.UPPER) != 0;
            return boxIsClear(player, world, AxisAlignedBB.getBoundingBoxFromPool(x, y + (top ? 0.5D : 0.0D), z,
                    x + 1, y + (top ? 1.0D : 0.5D), z + 1));
        }
        try {
            for(int part : RewindStairShape.parts(world, x, y, z, metadata)) {
                RewindStairShape.setBounds(block, metadata, part);
                if(!boxIsClear(player, world, block.getCollisionBoundingBoxFromPool(world, x, y, z))) {
                    return false;
                }
            }
            return true;
        } finally {
            block.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private static boolean boxIsClear(EntityPlayer player, World world, AxisAlignedBB box) {
        return !player.boundingBox.intersectsWith(box) && world.checkIfAABBIsClear(box);
    }

    private static void finish(ItemStack stack, World world, int x, int y, int z, Block block) {
        ItemBlock.rewindPlacementSound(world, x, y, z, block);
        --stack.stackSize;
    }
}
