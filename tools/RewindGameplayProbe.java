package net.minecraft.src;

import java.io.File;

public final class RewindGameplayProbe {
    public static void main(String[] args) throws Exception {
        World world = new World(newSaveHandler(new File(args[0])), "RewindProbe", 173L, null);
        world.difficultySetting = 2;
        checkSlimes(world);
        checkRose(world);
        checkRottenFlesh(world);
        checkStorageBlocks(world);
        checkRedstoneBlock(world);
        checkBlockSounds();
        checkContentRegistry();
        checkLapis(world);
        checkSlimeBlock(world);
        System.out.println("Rewind gameplay probe passed");
    }

    private static ISaveHandler newSaveHandler(File root) throws ReflectiveOperationException {
        Class<?> handler;
        try {
            handler = Class.forName("net.minecraft.src.SaveHandler");
        } catch(ClassNotFoundException serverMappings) {
            handler = Class.forName("net.minecraft.src.SaveOldDir");
        }
        return (ISaveHandler)handler.getConstructor(File.class, String.class, boolean.class)
                .newInstance(root, "RewindProbe", true);
    }

    private static void checkSlimes(World world) {
        for(int x = 6; x <= 10; ++x) {
            for(int z = 6; z <= 10; ++z) {
                world.setBlock(x, 95, z, Block.stone.blockID);
                world.setBlock(x, 96, z, 0);
                world.setBlock(x, 97, z, 0);
                world.setBlock(x, 98, z, 0);
                world.setBlock(x, 99, z, Block.stone.blockID);
            }
        }

        EntitySlime large = newSlime(world, 96);
        require(large.getCanSpawnHere() && sizeOf(large) == 4, "large slime fits in a tall chamber");

        world.setBlock(8, 98, 8, Block.stone.blockID);
        EntitySlime medium = newSlime(world, 96);
        require(medium.getCanSpawnHere() && sizeOf(medium) == 2, "large slime falls back to medium");

        world.setBlock(8, 97, 8, Block.stone.blockID);
        EntitySlime small = newSlime(world, 96);
        require(small.getCanSpawnHere() && sizeOf(small) == 1, "medium slime falls back to small");

        world.setBlock(8, 96, 8, Block.stone.blockID);
        require(!newSlime(world, 96).getCanSpawnHere(), "solid block rejects every size");
        require(!newSlime(world, 110).getCanSpawnHere(), "open sky rejects a slime");

        world.setBlock(8, 96, 8, 0);
        world.difficultySetting = 0;
        require(!newSlime(world, 96).getCanSpawnHere(), "Peaceful rejects cave slimes");
        world.difficultySetting = 2;
    }

    private static EntitySlime newSlime(World world, int y) {
        EntitySlime slime = new EntitySlime(world);
        slime.setSlimeSize(4);
        slime.setLocationAndAngles(8.5D, y, 8.5D, 0.0F, 0.0F);
        return slime;
    }

    private static int sizeOf(EntitySlime slime) {
        NBTTagCompound data = new NBTTagCompound();
        slime.writeEntityToNBT(data);
        return data.getInteger("Size") + 1;
    }

    private static void checkRose(World world) {
        require(Block.rewindCyanRose.blockID == 112, "cyan rose ID");
        require(Item.itemsList[112] instanceof ItemBlock, "cyan rose has a block inventory item");
        world.setBlock(8, 101, 8, Block.grass.blockID);
        require(Block.rewindCyanRose.canBlockStay(world, 8, 102, 8), "cyan rose survives on lit grass");
        world.setBlock(8, 101, 8, Block.stone.blockID);
        require(!Block.rewindCyanRose.canBlockStay(world, 8, 102, 8), "cyan rose rejects stone");

        ProbePlayer player = new ProbePlayer(world);
        InventoryCrafting grid = new InventoryCrafting(new ContainerPlayer(player.inventory, true), 2, 2);
        grid.setInventorySlotContents(1, new ItemStack(Block.rewindCyanRose));
        ItemStack result = CraftingManager.getInstance().findMatchingRecipe(grid);
        require(result != null && result.itemID == Item.dyePowder.shiftedIndex
                && result.stackSize == 2 && result.getItemDamage() == 6, "rose crafts two cyan dyes");
    }

    private static void checkRottenFlesh(World world) {
        Item food = Item.rewindRottenFlesh;
        require(food.shiftedIndex == 756 && Item.itemsList[756] == food, "rotten flesh item ID");
        require(new EntityZombie(world).getDropItemId() == 756, "zombies drop rotten flesh");

        ProbePlayer player = new ProbePlayer(world);
        player.health = 10;
        ItemStack stack = new ItemStack(food);
        food.onItemRightClick(stack, world, player);
        require(stack.stackSize == 0 && player.health == 14, "eating consumes food and heals two hearts");

        require(player.isRewindPoisoned(), "consuming flesh activates poison immediately");
        ProbePlayer emptyStackPlayer = new ProbePlayer(world);
        food.onItemRightClick(stack, world, emptyStackPlayer);
        require(stack.stackSize == 0 && !emptyStackPlayer.isRewindPoisoned(), "an empty stack cannot apply poison");

        world.difficultySetting = 0;
        for(int tick = 0; tick < 25; ++tick) {
            player.onUpdate();
        }
        world.difficultySetting = 2;
        require(player.health == 13, "poison deals half a heart on its first interval");

        NBTTagCompound save = new NBTTagCompound();
        player.writeEntityToNBT(save);
        require(save.getInteger("RewindPoisonTicks") == 275, "save retains remaining poison");
        ProbePlayer reloaded = new ProbePlayer(world);
        reloaded.readEntityFromNBT(save);
        require(reloaded.isRewindPoisoned(), "loading restores the active poison status");
        reloaded.health = 2;
        for(int tick = 0; tick < 275; ++tick) {
            reloaded.tickRewindPoison();
        }
        require(reloaded.health == 1, "poison stops dealing damage at half a heart");
        reloaded.health = 15;
        reloaded.tickRewindPoison();
        require(reloaded.health == 15 && !reloaded.isRewindPoisoned(), "poison expires after 300 total ticks");
    }

    private static InventoryCrafting newGrid(World world, int size) {
        ProbePlayer player = new ProbePlayer(world);
        return new InventoryCrafting(new ContainerPlayer(player.inventory, true), size, size);
    }

    private static void checkStorageBlocks(World world) throws Exception {
        checkPackedRecipe(world, Item.coal, Block.rewindCoalBlock);
        checkPackedRecipe(world, Item.redstone, Block.rewindRedstoneBlock);
        checkPackedRecipe(world, Item.slimeBall, Block.rewindSlimeBlock);

        InventoryCrafting grid = newGrid(world, 3);
        for(int slot = 0; slot < 9; ++slot) {
            grid.setInventorySlotContents(slot, new ItemStack(Item.coal, 1, 1));
        }
        require(CraftingManager.getInstance().findMatchingRecipe(grid) == null, "charcoal cannot make a coal block");
        java.lang.reflect.Method fuel = TileEntityFurnace.class.getDeclaredMethod("getItemBurnTime", ItemStack.class);
        fuel.setAccessible(true);
        int burnTime = (Integer)fuel.invoke(new TileEntityFurnace(), new ItemStack(Block.rewindCoalBlock));
        require(burnTime == 16000, "coal block is valid furnace fuel");

        InventoryCrafting obsidian = newGrid(world, 2);
        for(int slot = 0; slot < 3; ++slot) {
            obsidian.setInventorySlotContents(slot, new ItemStack(Block.obsidian));
        }
        obsidian.setInventorySlotContents(3, new ItemStack(Item.bucketWater));
        ItemStack result = CraftingManager.getInstance().findMatchingRecipe(obsidian);
        require(result != null && result.itemID == Block.rewindCryingObsidian.blockID && result.stackSize == 1,
                "three obsidian and a water bucket craft crying obsidian");
        new SlotCrafting(new ProbePlayer(world), obsidian, new InventoryCraftResult(), 0, 0, 0).onPickupFromSlot(result);
        require(obsidian.getStackInSlot(0) == null && obsidian.getStackInSlot(1) == null
                && obsidian.getStackInSlot(2) == null
                && obsidian.getStackInSlot(3).getItem() == Item.bucketEmpty, "crafting returns an empty bucket");
        require(Item.pickaxeDiamond.canHarvestBlock(Block.rewindCryingObsidian)
                && !Item.pickaxeSteel.canHarvestBlock(Block.rewindCryingObsidian), "crying obsidian requires a diamond pickaxe");

    }

    private static void checkRedstoneBlock(World world) {
        int source = Block.rewindRedstoneBlock.blockID;
        world.setBlockWithNotify(8, 108, 8, Block.stone.blockID);
        world.setBlockWithNotify(8, 109, 8, Block.redstoneWire.blockID);
        world.setBlockWithNotify(7, 109, 8, source);
        for(int side = 0; side < 6; ++side) {
            require(world.isBlockIndirectlyProvidingPowerTo(7, 109, 8, side), "source outputs on side " + side);
            require(!world.isBlockProvidingPowerTo(7, 109, 8, side), "source does not energize another solid block");
        }
        require(world.getBlockMetadata(8, 109, 8) == 15, "redstone block powers adjacent wire");
        world.setBlockWithNotify(7, 109, 8, 0);
        require(world.getBlockMetadata(8, 109, 8) == 0, "removing source unpowers wire");

        int piston = Block.pistonBase.blockID;
        world.setBlockAndMetadata(8, 110, 8, piston, 3);
        world.setBlockWithNotify(8, 112, 8, source);
        require((world.getBlockMetadata(8, 110, 8) & 8) != 0, "source two blocks above extends piston");
        finishPiston(world, 8, 110, 9);
        world.setBlockWithNotify(8, 112, 8, 0);
        finishPiston(world, 8, 110, 8);
        require(world.getBlockId(8, 110, 8) == piston && world.getBlockMetadata(8, 110, 8) == 3,
                "removing source two blocks above retracts piston");

        int y = 122;
        world.setBlockAndMetadata(8, y - 1, 8, piston, 3);
        world.setBlockAndMetadata(8, y, 8, piston, 5);
        world.setBlockWithNotify(9, y, 8, source);
        require((world.getBlockMetadata(8, y - 1, 8) & 8) != 0, "diagonal source extends piston");
        finishPiston(world, 8, y - 1, 9);

        world.setBlockWithNotify(10, y - 1, 9, Block.stone.blockID);
        world.setBlockWithNotify(10, y, 9, Block.redstoneWire.blockID);
        Block.pistonBase.playBlock(world, 8, y, 8, 0, 5);
        finishPiston(world, 10, y, 8);
        world.TickUpdates(true);
        finishPiston(world, 8, y - 1, 8);
        require(world.getBlockId(8, y - 1, 8) == piston && world.getBlockMetadata(8, y - 1, 8) == 3,
                "moving the source away updates an already extended piston");
        require(world.getBlockMetadata(10, y, 9) == 15, "moving the source into range turns on dust");
    }

    private static void checkBlockSounds() {
        require(Block.rewindCyanRose.stepSound == Block.soundGrassFootstep, "cyan rose uses grass sounds");
        require(Block.rewindCoalBlock.stepSound.getPitch() < Block.soundStoneFootstep.getPitch(),
                "coal block has a lower stone sound");
        require(RewindBlockSounds.place(Block.rewindRedstoneBlock, "").equals("place.rewindmetal"),
                "redstone block placement has a metallic impact");
        require(RewindBlockSounds.breakSound(Block.rewindCryingObsidian, "").equals("break.rewindobsidian"),
                "crying obsidian has a hard break sound");
        require(RewindBlockSounds.breakSound(Block.rewindSlimeBlock, "").equals("break.rewindslime"),
                "slime block has its own break sound");
    }

    private static void checkContentRegistry() {
        require(RewindContent.getBlock("rewind:cyan_rose") == Block.rewindCyanRose, "cyan rose registry entry");
        require(RewindContent.getBlock("rewind:slime_block") == Block.rewindSlimeBlock, "slime block registry entry");
        require(RewindContent.getItem("rewind:rotten_flesh") == Item.rewindRottenFlesh, "rotten flesh registry entry");
        require(RewindContent.getItem("rewind:lapis_pickaxe") == Item.rewindLapisPickaxe, "lapis pickaxe registry entry");
        require(Block.rewindCyanRose.blockIndexInTexture >= 256 && Block.rewindCoalBlock.blockIndexInTexture >= 256,
                "Rewind blocks use tiles beyond the original atlas");
    }

    private static void checkPackedRecipe(World world, Item ingredient, Block expected) {
        InventoryCrafting craft = newGrid(world, 3);
        for(int slot = 0; slot < 9; ++slot) {
            craft.setInventorySlotContents(slot, new ItemStack(ingredient));
        }
        ItemStack packed = CraftingManager.getInstance().findMatchingRecipe(craft);
        require(packed != null && packed.itemID == expected.blockID && packed.stackSize == 1, "pack nine ingredients");
        InventoryCrafting unpack = newGrid(world, 2);
        unpack.setInventorySlotContents(2, packed);
        ItemStack result = CraftingManager.getInstance().findMatchingRecipe(unpack);
        require(result != null && result.getItem() == ingredient && result.stackSize == 9, "unpack to nine ingredients");
    }

    private static void checkLapis(World world) {
        checkToolRecipe(world, Item.rewindLapisSword, "#  #  S  ");
        checkToolRecipe(world, Item.rewindLapisPickaxe, "### S  S ");
        checkToolRecipe(world, Item.rewindLapisAxe, "## #S  S ");
        checkToolRecipe(world, Item.rewindLapisShovel, "#  S  S  ");
        checkToolRecipe(world, Item.rewindLapisHoe, "##  S  S ");

        ItemStack pick = new ItemStack(Item.rewindLapisPickaxe);
        ItemStack hoe = new ItemStack(Item.rewindLapisHoe);
        require(Item.rewindLapisPickaxe.canHarvestBlock(Block.oreLapis), "lapis pickaxe reaches iron harvest tier");
        require(Item.rewindLapisPickaxe.getStrVsBlock(pick, Block.stone) == 4.75F, "lapis mining speed");
        require(Item.rewindLapisHoe.getStrVsBlock(hoe, Block.grass) == 1.0F
                && !RewindLapisTools.hasSilkTouch(hoe), "lapis hoe remains an agricultural tool");
        require(!RewindLapisTools.canSilkHarvest(Block.oreLapis, new ItemStack(Item.pickaxeSteel)),
                "iron pickaxe does not get silk touch");

        ProbePlayer player = new ProbePlayer(world);
        boolean silk = RewindLapisTools.canSilkHarvest(Block.oreLapis, pick);
        require(silk, "lapis pickaxe applies silk to lapis ore");
        int before = world.loadedEntityList.size();
        RewindLapisTools.harvest(Block.oreLapis, silk, world, player, 8, 112, 8, 0);
        require(world.loadedEntityList.size() == before + 1, "silk touch spawns one item entity");
        EntityItem ore = (EntityItem)world.loadedEntityList.get(before);
        require(ore.item.itemID == Block.oreLapis.blockID && ore.item.stackSize == 1, "silk touch drops an intact ore block");
        int normal = Block.oreLapis.idDropped(0, world.rand);
        require(normal == Item.dyePowder.shiftedIndex, "normal lapis ore drop remains lapis dye");
    }

    private static void checkToolRecipe(World world, Item expected, String template) {
        InventoryCrafting grid = newGrid(world, 3);
        for(int slot = 0; slot < 9; ++slot) {
            char symbol = template.charAt(slot);
            if(symbol == '#') {
                grid.setInventorySlotContents(slot, new ItemStack(Item.dyePowder, 1, 4));
            } else if(symbol == 'S') {
                grid.setInventorySlotContents(slot, new ItemStack(Item.stick));
            }
        }
        ItemStack result = CraftingManager.getInstance().findMatchingRecipe(grid);
        require(result != null && result.getItem() == expected && expected.getMaxDamage() == 179, "lapis tool recipe and durability");
    }

    private static void checkSlimeBlock(World world) {
        world.setBlockWithNotify(8, 114, 8, Block.rewindSlimeBlock.blockID);
        ProbePlayer player = new ProbePlayer(world);
        player.setPosition(8.5D, 115.2D + player.yOffset, 8.5D);
        player.fallDistance = 9.0F;
        player.motionY = -0.8D;
        player.moveEntity(0.0D, player.motionY, 0.0D);
        require(player.onGround && player.health == 20 && player.fallDistance == 0.0F && player.motionY > 0.0D,
                "landing on slime bounces and prevents fall damage");

        player.sneaking = true;
        player.setPosition(8.5D, 115.2D + player.yOffset, 8.5D);
        player.fallDistance = 9.0F;
        player.motionY = -0.8D;
        player.moveEntity(0.0D, player.motionY, 0.0D);
        require(player.onGround && player.health < 20 && player.motionY == 0.0D, "sneaking suppresses bounce");

        int y = 117;
        world.setBlockAndMetadata(7, y, 8, Block.pistonStickyBase.blockID, 5);
        world.setBlockWithNotify(8, y, 8, Block.rewindSlimeBlock.blockID);
        world.setBlockAndMetadata(8, y, 9, Block.cloth.blockID, 5);
        world.setBlockWithNotify(8, y, 7, Block.rewindCryingObsidian.blockID);
        Block.pistonStickyBase.playBlock(world, 7, y, 8, 0, 5);
        checkMoving(world, 9, y, 8, Block.rewindSlimeBlock.blockID);
        checkMoving(world, 9, y, 9, Block.cloth.blockID);
        require(world.getBlockId(8, y, 7) == Block.rewindCryingObsidian.blockID, "side immovable block is ignored");
        require(world.getBlockId(8, y, 9) == 0, "adhesion clears the original side block");
        finishPiston(world, 8, y, 8);
        finishPiston(world, 9, y, 8);
        finishPiston(world, 9, y, 9);
        require(world.getBlockMetadata(9, y, 9) == 5, "piston preserves moved block metadata");

        Block.pistonStickyBase.playBlock(world, 7, y, 8, 1, 5);
        checkMoving(world, 8, y, 8, Block.rewindSlimeBlock.blockID);
        checkMoving(world, 8, y, 9, Block.cloth.blockID);
        finishPiston(world, 7, y, 8);
        finishPiston(world, 8, y, 8);
        finishPiston(world, 8, y, 9);
        world.setBlockWithNotify(9, y, 9, Block.rewindCryingObsidian.blockID);
        Block.pistonStickyBase.playBlock(world, 7, y, 8, 0, 5);
        require(world.getBlockId(8, y, 8) == Block.rewindSlimeBlock.blockID
                && world.getBlockId(8, y, 9) == Block.cloth.blockID,
                "obstruction in attached block's path prevents the entire push");
    }

    private static void checkMoving(World world, int x, int y, int z, int id) {
        TileEntity tile = world.getBlockTileEntity(x, y, z);
        require(tile instanceof TileEntityPiston && ((TileEntityPiston)tile).getStoredBlockID() == id,
                "expected piston animation for attached block " + id);
    }

    private static void finishPiston(World world, int x, int y, int z) {
        TileEntity tile = world.getBlockTileEntity(x, y, z);
        if(tile != null) {
            for(int tick = 0; tick < 4; ++tick) {
                tile.updateEntity();
            }
        }
    }

    private static void require(boolean condition, String description) {
        if(!condition) {
            throw new AssertionError(description);
        }
    }

    private static final class ProbePlayer extends EntityPlayer {
        boolean sneaking;

        ProbePlayer(World world) {
            super(world);
        }

        @Override
        public boolean isSneaking() {
            return sneaking;
        }

        public void func_6420_o() {
        }
    }
}
