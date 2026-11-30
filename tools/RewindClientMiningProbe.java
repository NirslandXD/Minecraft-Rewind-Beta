package net.minecraft.src;

import java.io.File;
import net.minecraft.client.Minecraft;

public final class RewindClientMiningProbe {
    public static void main(String[] args) {
        World world = new World(new SaveHandler(new File(args[0]), "ClientMining", true), "ClientMining", 173L, null);
        Minecraft client = new Minecraft(null, null, null, 854, 480, false) {
            @Override
            public void displayUnexpectedThrowable(UnexpectedThrowable problem) {
                throw new AssertionError(problem);
            }
        };
        client.theWorld = world;
        client.thePlayer = new EntityPlayerSP(client, world, new Session("MiningProbe", ""), 0) {
            @Override
            public void addStat(StatBase stat, int amount) {
            }
        };
        PlayerControllerSP controller = new PlayerControllerSP(client);
        checkLastUse(world, controller, client.thePlayer, Item.pickaxeSteel, Item.dyePowder.shiftedIndex);
        checkLastUse(world, controller, client.thePlayer, Item.rewindLapisPickaxe, Block.oreLapis.blockID);
        checkLastUse(world, controller, client.thePlayer, Item.pickaxeWood, 0);
        client.running = false;
        System.out.println("Client mining controller probe passed");
    }

    private static void checkLastUse(World world, PlayerControllerSP controller, EntityPlayer player, Item item, int dropId) {
        int x = 8;
        int y = 111;
        int z = 8;
        ItemStack worn = new ItemStack(item, 1, item.getMaxDamage());
        player.inventory.setInventorySlotContents(player.inventory.currentItem, worn);
        world.setBlockWithNotify(x, y, z, Block.oreLapis.blockID);
        int start = world.loadedEntityList.size();
        if (!controller.sendBlockRemoved(x, y, z, 1) || world.getBlockId(x, y, z) != 0
                || player.getCurrentEquippedItem() != null) {
            throw new AssertionError("Last-use mining did not break the block and consume the tool");
        }
        int end = world.loadedEntityList.size();
        if (dropId == 0 ? end != start : end <= start) {
            throw new AssertionError("Last-use mining produced the wrong number of drops");
        }
        for (int index = start; index < end; ++index) {
            if (((EntityItem) world.loadedEntityList.get(index)).item.itemID != dropId) {
                throw new AssertionError("Last-use mining produced the wrong drop item");
            }
        }
    }
}
