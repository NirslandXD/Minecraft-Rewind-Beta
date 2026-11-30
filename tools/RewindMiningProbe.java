package net.minecraft.src;

final class RewindMiningProbe {
    private RewindMiningProbe() {
    }

    static void run(World world, EntityPlayer player) {
        ItemStack axe = new ItemStack(Item.axeSteel);
        ItemStack pickaxe = new ItemStack(Item.pickaxeSteel);
        Block[] axeBlocks = {Block.workbench, Block.stairCompactPlanks, Block.fence, Block.doorWood,
            Block.ladder, Block.signPost, Block.signWall, Block.pumpkin, Block.pumpkinLantern,
            Block.pressurePlatePlanks, Block.jukebox, Block.musicBlock};
        Block[] pickaxeBlocks = {Block.stoneOvenIdle, Block.stoneOvenActive, Block.stairCompactCobblestone,
            Block.brick, Block.oreRedstone, Block.oreRedstoneGlowing, Block.doorSteel, Block.blocksList[66],
            Block.railPowered, Block.railDetector, Block.dispenser, Block.pressurePlateStone, Block.mobSpawner};
        assertEffective(axe, axeBlocks);
        assertEffective(pickaxe, pickaxeBlocks);

        player.setPosition(8.5D, 112.0D, 8.5D);
        player.onGround = true;
        Block[] slabs = {Block.stairSingle, Block.stairDouble};
        for (Block slab : slabs) {
            player.inventory.mainInventory[player.inventory.currentItem] = null;
            require(slab.canHarvestWith(player, 2), "wooden slab can be harvested by hand");
            require(!slab.canHarvestWith(player, 0), "stone slab still needs a pickaxe");
            float handSpeed = slab.blockStrength(player, 2);
            player.inventory.mainInventory[player.inventory.currentItem] = axe;
            require(slab.blockStrength(player, 2) > handSpeed, "axe speeds up wooden slab mining");
            player.inventory.mainInventory[player.inventory.currentItem] = pickaxe;
            require(slab.blockStrength(player, 2) == handSpeed, "pickaxe leaves wooden slab mining at hand speed");
            require(slab.canHarvestWith(player, 0), "stone slab accepts a valid pickaxe");
        }
        require(BlockStep.validSlabVariant(-1) == 0 && BlockStep.validSlabVariant(4) == 0
                && BlockStep.validSlabVariant(15) == 0 && BlockStep.validSlabVariant(3) == 3,
                "slab metadata fallback preserves valid variants");
        player.inventory.mainInventory[player.inventory.currentItem] = null;
        checkRecipes();
        checkFurnace(world);
    }

    private static void checkRecipes() {
        CraftingManager crafting = CraftingManager.getInstance();
        ItemStack output = new ItemStack(Item.diamond);
        int registered = crafting.getRecipeList().size();
        crafting.addRecipe(null, "#", '#', Item.stick);
        crafting.addRecipe(output, "#", '#', null);
        crafting.addRecipe(output, "#", '#');
        crafting.addRecipe(output, new String[]{"#", "##"}, '#', Item.stick);
        crafting.addShapelessRecipe(null, Item.stick);
        crafting.addShapelessRecipe(output, Item.stick, null);
        require(crafting.getRecipeList().size() == registered, "malformed recipes are rejected before registration");
    }

    private static void checkFurnace(World world) {
        int x = 10;
        int y = 111;
        int z = 10;
        world.setBlockWithNotify(x, y, z, Block.stoneOvenIdle.blockID);
        TileEntityFurnace furnace = (TileEntityFurnace) world.getBlockTileEntity(x, y, z);
        furnace.setInventorySlotContents(0, new ItemStack(Block.cobblestone));
        furnace.setInventorySlotContents(1, new ItemStack(Item.bucketLava));
        furnace.updateEntity();
        ItemStack fuelRemainder = furnace.getStackInSlot(1);
        require(furnace.furnaceBurnTime == 20000 && fuelRemainder != null
                && fuelRemainder.getItem() == Item.bucketEmpty && fuelRemainder.stackSize == 1,
                "a lava bucket starts the burn and returns one empty bucket in the fuel slot");
        for (int tick = 1; tick < 200; ++tick) {
            furnace.updateEntity();
        }
        ItemStack output = furnace.getStackInSlot(2);
        require(output != null && output.itemID == Block.stone.blockID && output.stackSize == 1,
                "fuel remainder preserves regular output");
        require(furnace.getStackInSlot(1) == fuelRemainder && fuelRemainder.stackSize == 1,
                "later smelting ticks neither consume nor duplicate the empty bucket");

        furnace.furnaceBurnTime = 0;
        furnace.setInventorySlotContents(0, new ItemStack(Block.cobblestone));
        furnace.setInventorySlotContents(1, new ItemStack(Item.bucketLava, 2));
        int entitiesBefore = world.loadedEntityList.size();
        furnace.updateEntity();
        ItemStack remainingFuel = furnace.getStackInSlot(1);
        require(remainingFuel != null && remainingFuel.getItem() == Item.bucketLava && remainingFuel.stackSize == 1,
                "overstacked old fuel consumes only one lava bucket");
        require(world.loadedEntityList.size() == entitiesBefore + 1
                && ((EntityItem) world.loadedEntityList.get(entitiesBefore)).item.getItem() == Item.bucketEmpty,
                "overstacked fuel drops one bucket while the remaining fuel retains the slot");

        furnace.furnaceBurnTime = 0;
        furnace.setInventorySlotContents(1, new ItemStack(Block.stairSingle, 1, 3));
        furnace.updateEntity();
        require(furnace.furnaceBurnTime == 0 && furnace.getStackInSlot(1).stackSize == 1,
                "nonwood slab is never consumed as fuel");
        furnace.setInventorySlotContents(1, new ItemStack(Block.stairSingle, 1, 2));
        furnace.updateEntity();
        require(furnace.furnaceBurnTime == 150 && furnace.getStackInSlot(1) == null,
                "wooden slab burns for half the time of planks");
    }

    private static void assertEffective(ItemStack tool, Block[] blocks) {
        for (Block block : blocks) {
            require(tool.getStrVsBlock(block) > 1.0F, "ineffective tool for block ID " + block.blockID);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
