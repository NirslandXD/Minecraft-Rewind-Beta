package net.minecraft.src;

final class RewindLapisTools {
    static void addRecipes(CraftingManager crafting) {
        ItemStack lapis = new ItemStack(Item.dyePowder, 1, 4);
        crafting.addRecipe(new ItemStack(Item.rewindLapisSword), "#", "#", "S", '#', lapis, 'S', Item.stick);
        crafting.addRecipe(new ItemStack(Item.rewindLapisPickaxe), "###", " S ", " S ", '#', lapis, 'S', Item.stick);
        crafting.addRecipe(new ItemStack(Item.rewindLapisAxe), "##", "#S", " S", '#', lapis, 'S', Item.stick);
        crafting.addRecipe(new ItemStack(Item.rewindLapisShovel), "#", "S", "S", '#', lapis, 'S', Item.stick);
        crafting.addRecipe(new ItemStack(Item.rewindLapisHoe), "##", " S", " S", '#', lapis, 'S', Item.stick);
    }

    static boolean hasSilkTouch(ItemStack stack) {
        if(stack == null) {
            return false;
        }
        Item tool = stack.getItem();
        return tool == Item.rewindLapisPickaxe || tool == Item.rewindLapisAxe || tool == Item.rewindLapisShovel;
    }

    static boolean canSilkHarvest(Block block, ItemStack stack) {
        if(block == null || !hasSilkTouch(stack)) {
            return false;
        }
        Item tool = stack.getItem();
        if(tool == Item.rewindLapisPickaxe) {
            return block == Block.stone || block == Block.oreCoal || block == Block.oreLapis
                    || block == Block.oreDiamond || block == Block.oreRedstone || block == Block.oreRedstoneGlowing
                    || block == Block.glass || block == Block.ice || block == Block.glowStone;
        }
        if(tool == Item.rewindLapisAxe) {
            return block == Block.bookShelf || block == Block.leaves;
        }
        return block == Block.grass || block == Block.blockSnow || block == Block.blockClay;
    }

    static void harvest(Block block, boolean silk, World world, EntityPlayer player, int x, int y, int z, int metadata) {
        if(!silk) {
            block.harvestBlock(world, player, x, y, z, metadata);
            return;
        }
        player.addStat(StatList.mineBlockStatArray[block.blockID], 1);
        Block drop = block == Block.oreRedstoneGlowing ? Block.oreRedstone : block;
        int damage = block == Block.leaves ? metadata & 3 : 0;
        block.dropBlockAsItem_do(world, x, y, z, new ItemStack(drop, 1, damage));
    }
}
