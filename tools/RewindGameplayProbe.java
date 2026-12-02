package net.minecraft.src;

import java.io.File;

public final class RewindGameplayProbe {
    public static void main(String[] args) throws Exception {
        checkContentRegistry();
        World world = new World(newSaveHandler(new File(args[0])), "RewindProbe", 173L, null);
        world.difficultySetting = 2;
        checkSlimes(world);
        checkGameModes(world);
        checkPrecisePlacement(world);
        RewindInventoryProbe.run(world, new ProbePlayer(world));
        checkRose(world);
        checkRottenFlesh(world);
        checkStorageBlocks(world);
        checkLapis(world);
        RewindMiningProbe.run(world, new ProbePlayer(world));
        checkSlimeBlock(world);
        RewindVanillaFixProbe.run(world);
        System.out.println("Rewind gameplay probe passed");
    }

    private static void checkPrecisePlacement(World world) {
        int x = 24, y = 116, z = 24;
        ProbePlayer player = new ProbePlayer(world);
        player.setPosition(x - 3.5D, y, z + 0.5D);
        world.setBlock(x, y, z, Block.stone.blockID);
        world.setBlock(x + 1, y, z, 0);
        ItemStack slabs = new ItemStack(Block.stairSingle, 2, 2);
        require(RewindPlacement.place(slabs, player, world, x, y, z, 5, true), "place upper wooden slab from a side");
        require(world.getBlockMetadata(x + 1, y, z) == (BlockStep.UPPER | 2)
                && BlockStep.isWoodenSlab(world.getBlockMetadata(x + 1, y, z)), "upper slab retains its material");
        AxisAlignedBB bounds = Block.stairSingle.getCollisionBoundingBoxFromPool(world, x + 1, y, z);
        require(bounds.minY == y + 0.5D && bounds.maxY == y + 1.0D, "upper slab collides against its real half");
        require(RewindPlacement.place(slabs, player, world, x + 1, y, z, 0, false)
                && world.getBlockId(x + 1, y, z) == Block.stairDouble.blockID
                && world.getBlockMetadata(x + 1, y, z) == 2 && slabs.stackSize == 0, "matching slabs merge and consume one item each");

        world.setBlock(x, y, z + 1, 0);
        ItemStack stairs = new ItemStack(Block.stairCompactCobblestone, 1);
        require(RewindPlacement.place(stairs, player, world, x, y, z, 3, true), "place upside-down stairs");
        int stairMeta = world.getBlockMetadata(x, y, z + 1);
        require((stairMeta & RewindStairShape.UPPER) != 0 && stairs.stackSize == 0, "stair placement preserves its upper half");
        world.setBlockAndMetadata(x, y, z + 1, Block.stairCompactCobblestone.blockID, 0);
        world.setBlockAndMetadata(x + 1, y, z + 1, Block.stairCompactCobblestone.blockID, 2);
        int[] corner = RewindStairShape.parts(world, x, y, z + 1, 0);
        require(corner.length == 2 && corner[1] == 8, "perpendicular stairs form an outer corner");
        require(RewindPlacement.decodeSide(RewindPlacement.encodeSide(5, true)) == 5
                && RewindPlacement.hasUpperSideFlag(RewindPlacement.encodeSide(5, true)), "upper placement face round trip");
    }

    private static void checkContentRegistry() {
        String[] blocks = {"cyan_rose", "coal_block", "redstone_block", "crying_obsidian", "slime_block"};
        for(int i = 0; i < blocks.length; ++i) {
            String key = "rewind:" + blocks[i];
            int id = 112 + i;
            require(RewindContent.getBlock(key) == Block.blocksList[id], "block key resolves legacy ID " + id);
            require(RewindContent.getItem(key) == Item.itemsList[id], "block key resolves its ItemBlock " + id);
        }

        String[] items = {"lapis_pickaxe", "lapis_axe", "lapis_shovel", "lapis_hoe", "rotten_flesh"};
        int[] itemIds = {557, 558, 559, 560, 756};
        for(int i = 0; i < items.length; ++i) {
            Item item = RewindContent.getItem("rewind:" + items[i]);
            require(item != null && item.shiftedIndex == itemIds[i], "item key resolves legacy ID " + itemIds[i]);
            NBTTagCompound tag = new ItemStack(item).writeToNBT(new NBTTagCompound());
            require(new ItemStack(tag).itemID == itemIds[i], "legacy stack ID survives an NBT round trip");
        }
        require(RewindContent.getItem("rewind:lapis_sword") == null, "removed sword remains retired");
        require(RewindContent.getBlock("rewind:missing") == null, "unknown keys do not resolve");

        try {
            RewindContent.registerBlock(1, RewindSprite.CYAN_ROSE, (id, tile) -> {
                throw new AssertionError("a rejected registration ran its factory");
            });
            throw new AssertionError("registry accepted a duplicate key and occupied ID");
        } catch(IllegalArgumentException expected) {
            require(Block.blocksList[1] == Block.stone, "rejected registration preserves the vanilla block");
        }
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
        int caveY = 39;
        prepareSlimeChamber(world, caveY);
        prepareSlimeChamber(world, 96);

        require(!world.canBlockSeeTheSky(8, 96, 8), "surface fixture has a roof");
        require(!newSlime(world, 96).getCanSpawnHere(), "a roofed surface spot rejects slimes");
        require(!newSlime(world, caveY + 1).getCanSpawnHere(), "Y=40 rejects slimes");

        EntitySlime large = newSlime(world, caveY);
        require(large.getCanSpawnHere() && sizeOf(large) == 4, "large slime fits in a tall chamber below Y=40");

        world.setBlock(8, caveY + 2, 8, Block.stone.blockID);
        EntitySlime medium = newSlime(world, caveY);
        require(medium.getCanSpawnHere() && sizeOf(medium) == 2, "large slime falls back to medium");

        world.setBlock(8, caveY + 1, 8, Block.stone.blockID);
        EntitySlime small = newSlime(world, caveY);
        require(small.getCanSpawnHere() && sizeOf(small) == 1, "medium slime falls back to small");

        world.setBlock(8, caveY, 8, Block.stone.blockID);
        require(!newSlime(world, caveY).getCanSpawnHere(), "solid block rejects every size");

        world.setBlock(8, caveY, 8, 0);
        world.difficultySetting = 0;
        require(!newSlime(world, caveY).getCanSpawnHere(), "Peaceful rejects cave slimes");
        world.difficultySetting = 2;

        for(int y = caveY + 1; y < 128; ++y) {
            world.setBlock(8, y, 8, 0);
        }
        require(world.canBlockSeeTheSky(8, caveY, 8), "low spawn fixture is open to the sky");
        require(!newSlime(world, caveY).getCanSpawnHere(), "open sky rejects a slime below Y=40");
    }

    private static void prepareSlimeChamber(World world, int floorAirY) {
        for(int x = 6; x <= 10; ++x) {
            for(int z = 6; z <= 10; ++z) {
                world.setBlock(x, floorAirY - 1, z, Block.stone.blockID);
                world.setBlock(x, floorAirY, z, 0);
                world.setBlock(x, floorAirY + 1, z, 0);
                world.setBlock(x, floorAirY + 2, z, 0);
                world.setBlock(x, floorAirY + 3, z, Block.stone.blockID);
            }
        }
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

    private static void checkGameModes(World world) {
        ProbePlayer player = new ProbePlayer(world);
        player.health = 16;
        require(player.rewindMode() == RewindGameMode.SURVIVAL, "new players start in Survival");
        require(!RewindCreativeItems.give(player, Block.stone.blockID, 0, 0, false), "Survival cannot grant items");
        player.rewindSetFlying(true);
        require(!player.rewindIsFlying(), "Survival cannot enable flight");

        player.rewindSetMode(RewindGameMode.CREATIVE);
        player.rewindSetFlying(true);
        require(player.rewindIsFlying() && !player.noClip, "Creative flight preserves collisions");
        require(!player.attackEntityFrom(null, 8) && player.health == 16, "Creative is invulnerable");
        ItemStack pickaxe = new ItemStack(Item.pickaxeSteel);
        pickaxe.damageItem(20, player);
        require(pickaxe.getItemDamage() == 0, "Creative tools keep their durability");
        require(RewindCreativeItems.give(player, Block.cloth.blockID, 15, 0, false), "Creative grants valid variants");
        ItemStack wool = player.inventory.getStackInSlot(0);
        require(wool.stackSize == 64 && wool.getItemDamage() == 15, "Creative grants an intact stack");
        require(!RewindCreativeItems.give(player, Block.cloth.blockID, 16, 0, false), "Creative rejects invalid metadata");
        require(!RewindCreativeItems.give(player, Block.stone.blockID, 0, 9, false), "Creative rejects invalid hotbar slots");

        player.rewindSetMode(RewindGameMode.SPECTATOR);
        require(player.rewindIsFlying() && player.noClip && !player.canBePushed(), "Spectator can fly through blocks");
        require(!RewindCreativeItems.give(player, Block.stone.blockID, 0, 0, false), "Spectator cannot grant items");
        world.setBlock(13, 108, 8, Block.stone.blockID);
        player.setPosition(12.5D, 108.0D + player.yOffset, 8.5D);
        player.moveEntity(1.0D, 0.0D, 0.0D);
        require(player.posX == 13.5D, "Spectator moves into solid terrain");
        world.playerEntities.add(player);
        require(world.getClosestPlayer(13.5D, 108.0D, 8.5D, 10.0D) == null, "Mobs ignore spectators");
        world.playerEntities.remove(player);

        NBTTagCompound record = new NBTTagCompound();
        player.writeEntityToNBT(record);
        ProbePlayer restored = new ProbePlayer(world);
        restored.readEntityFromNBT(record);
        require(restored.rewindMode() == RewindGameMode.SPECTATOR && restored.noClip, "Saved modes reload with their traits");

        player.rewindSetMode(RewindGameMode.SURVIVAL);
        require(!player.rewindIsFlying() && !player.noClip, "Returning to Survival clears flight and noclip");
        require(world.getCollidingBoundingBoxes(player, player.boundingBox).isEmpty(), "Leaving Spectator inside a wall finds clear space");
        pickaxe.damageItem(1, player);
        require(pickaxe.getItemDamage() == 1, "Survival uses normal durability");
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
        require(player.rewindIsPoisoned(), "poison becomes visible immediately");

        for(int tick = 0; tick < 25; ++tick) {
            player.tickRewindPoison();
        }
        require(player.health == 13, "poison deals half a heart on its first interval");

        NBTTagCompound save = new NBTTagCompound();
        player.writeEntityToNBT(save);
        require(save.getInteger("RewindPoisonTicks") == 275, "save retains remaining poison");
        ProbePlayer reloaded = new ProbePlayer(world);
        reloaded.readEntityFromNBT(save);
        reloaded.health = 2;
        for(int tick = 0; tick < 275; ++tick) {
            reloaded.tickRewindPoison();
        }
        require(reloaded.health == 1, "poison stops dealing damage at half a heart");
        reloaded.health = 15;
        reloaded.tickRewindPoison();
        require(reloaded.health == 15 && !reloaded.rewindIsPoisoned(), "poison expires after 300 total ticks");

        int difficulty = world.difficultySetting;
        try {
            world.difficultySetting = 0;
            ProbePlayer peaceful = new ProbePlayer(world);
            peaceful.health = 20;
            food.onItemRightClick(new ItemStack(food), world, peaceful);
            require(peaceful.rewindIsPoisoned(), "rotten flesh applies poison on Peaceful");
            for(int tick = 0; tick < 25; ++tick) {
                peaceful.tickRewindPoison();
            }
            require(peaceful.health == 19, "Peaceful poison deals damage at full starting health");

            world.setBlock(8, 109, 8, Block.stone.blockID);
            world.setBlock(8, 110, 8, 0);
            world.setBlock(8, 111, 8, 0);
            peaceful.setLocationAndAngles(8.5D, 110.0D, 8.5D, 0.0F, 0.0F);
            peaceful.health = 2;
            for(int tick = 0; tick < 274; ++tick) {
                peaceful.tickRewindPoison();
                if(tick % 20 == 0) {
                    peaceful.ticksExisted = tick;
                    peaceful.onLivingUpdate();
                }
            }
            require(peaceful.health == 1 && peaceful.rewindIsPoisoned(),
                    "Peaceful regeneration cannot cancel poison before its final tick");
            peaceful.tickRewindPoison();
            require(peaceful.health == 1 && !peaceful.rewindIsPoisoned(),
                    "Peaceful poison expires at half a heart");
            peaceful.ticksExisted = 300;
            peaceful.onLivingUpdate();
            require(peaceful.health == 2, "Peaceful regeneration resumes after poison wears off");
        } finally {
            world.difficultySetting = difficulty;
        }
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

        world.setBlockWithNotify(8, 108, 8, Block.stone.blockID);
        world.setBlockWithNotify(8, 109, 8, Block.redstoneWire.blockID);
        world.setBlockWithNotify(7, 109, 8, Block.rewindRedstoneBlock.blockID);
        require(world.getBlockMetadata(8, 109, 8) == 15, "redstone block powers adjacent wire");
        world.setBlockWithNotify(7, 109, 8, 0);
        require(world.getBlockMetadata(8, 109, 8) == 0, "removing source unpowers wire");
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
        InventoryCrafting swordGrid = newGrid(world, 3);
        swordGrid.setInventorySlotContents(0, new ItemStack(Item.dyePowder, 1, 4));
        swordGrid.setInventorySlotContents(3, new ItemStack(Item.dyePowder, 1, 4));
        swordGrid.setInventorySlotContents(6, new ItemStack(Item.stick));
        require(Item.itemsList[556] == null && CraftingManager.getInstance().findMatchingRecipe(swordGrid) == null,
                "lapis sword is unregistered and cannot be crafted");
        NBTTagCompound oldSword = new NBTTagCompound();
        oldSword.setShort("id", (short)556);
        oldSword.setByte("Count", (byte)1);
        oldSword.setShort("Damage", (short)90);
        ItemStack migrated = new ItemStack(oldSword);
        require(migrated.getItem() == Item.swordSteel && migrated.stackSize == 1 && migrated.getItemDamage() == 125,
                "saved lapis sword becomes an iron sword with proportionate wear");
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
        checkSlimeWalking(world, player);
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

    private static void checkSlimeWalking(World world, ProbePlayer player) {
        world.setBlockWithNotify(9, 114, 8, Block.stone.blockID);
        moveOverBlock(player, 8.5D, 115.0D, -0.05D);
        require(player.onGround && Math.abs(player.motionX - 0.082D) < 1.0E-9D
                && Math.abs(player.motionZ + 0.041D) < 1.0E-9D, "walking on slime slows both horizontal axes");

        moveOverBlock(player, 9.5D, 115.0D, -0.05D);
        require(player.onGround && player.motionX == 0.2D, "walking on stone does not apply slime drag");

        moveOverBlock(player, 8.5D, 115.0D, 0.05D);
        require(!player.onGround && player.motionX == 0.2D, "rising off slime does not apply walking drag");

        player.sneaking = true;
        moveOverBlock(player, 8.5D, 115.0D, -0.05D);
        require(player.onGround && player.motionX == 0.2D, "sneaking bypasses slime drag");
        player.sneaking = false;

        player.rewindSetMode(RewindGameMode.CREATIVE);
        player.rewindSetFlying(true);
        moveOverBlock(player, 8.5D, 115.0D, -0.05D);
        require(player.motionX == 0.2D, "Creative flight bypasses slime drag");
        player.rewindSetMode(RewindGameMode.SURVIVAL);
    }

    private static void moveOverBlock(ProbePlayer player, double x, double feetY, double verticalSpeed) {
        player.setPosition(x, feetY + player.yOffset, 8.5D);
        player.motionX = 0.2D;
        player.motionY = verticalSpeed;
        player.motionZ = -0.1D;
        player.moveEntity(player.motionX, player.motionY, player.motionZ);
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
