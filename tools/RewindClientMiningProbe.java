package net.minecraft.src;

import java.io.File;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

public final class RewindClientMiningProbe {
    public static void main(String[] args) {
        World world = new World(new SaveHandler(new File(args[0]), "ClientMining", true), "ClientMining", 173L, null);
        Minecraft client = new Minecraft(null, null, null, 854, 480, false) {
            @Override
            public void displayGuiScreen(GuiScreen screen) {
                this.currentScreen = screen;
            }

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
        checkLocalModes(client, world, controller);
        client.running = false;
        System.out.println("Client mining controller probe passed");
    }

    private static void checkLocalModes(Minecraft client, World world, PlayerControllerSP controller) {
        EntityPlayerSP player = client.thePlayer;
        client.gameSettings = new GameSettings();
        client.playerController = controller;
        player.movementInput = new MovementInput();
        require(client.rewindModes.handleDebugKey(Keyboard.KEY_F3, true)
                && client.rewindModes.handleDebugKey(Keyboard.KEY_F4, true)
                && client.currentScreen instanceof GuiRewindModeSwitcher,
                "F3 and F4 route to the switcher");
        client.displayGuiScreen(null);

        client.rewindModes.handleLocalCommand("/gamemode creative");
        require(player.rewindMode() == RewindGameMode.CREATIVE, "single-player mode command switches locally");
        world.setBlockWithNotify(10, 111, 8, Block.bedrock.blockID);
        controller.clickBlock(10, 111, 8, 1);
        require(world.getBlockId(10, 111, 8) == 0, "single-player Creative breaks instantly");
        world.setBlockWithNotify(10, 110, 8, Block.stone.blockID);
        ItemStack planks = new ItemStack(Block.planks, 1);
        player.inventory.setInventorySlotContents(player.inventory.currentItem, planks);
        require(controller.sendPlaceBlock(player, world, planks, 10, 110, 8, 1)
                && planks.stackSize == 1 && world.getBlockId(10, 111, 8) == Block.planks.blockID,
                "single-player Creative places without consuming the held item");

        player.setPosition(8.5D, 121.0D, 8.5D);
        client.rewindModes.toggleCreativeFlight(player);
        player.movementInput.jump = true;
        player.moveEntityWithHeading(0.0F, 0.0F);
        require(player.rewindIsFlying() && player.posY > 121.0D && !player.noClip, "single-player Creative can ascend");

        client.rewindModes.requestMode(RewindGameMode.SPECTATOR);
        EntityPig target = new EntityPig(world);
        target.setPosition(12.5D, 121.0D, 8.5D);
        client.rewindModes.selectCamera(new MovingObjectPosition(target));
        require(client.rewindModes.tickCamera(player, false) && client.renderViewEntity == target,
                "single-player Spectator adopts the target camera");
        client.rewindModes.tickCamera(player, true);
        require(client.renderViewEntity == player && !client.rewindModes.hasCameraTarget(),
                "Sneak detaches the single-player Spectator camera");
        float oldSpeed = client.rewindModes.horizontalFlightSpeed(false);
        require(client.rewindModes.handleScroll(120) && client.rewindModes.horizontalFlightSpeed(false) > oldSpeed,
                "scrolling adjusts Spectator flight speed");
        require(!controller.sendBlockRemoved(10, 111, 8, 1) && world.getBlockId(10, 111, 8) == Block.planks.blockID,
                "single-player Spectator cannot destroy blocks");
    }

    private static void require(boolean condition, String problem) {
        if (!condition) {
            throw new AssertionError(problem);
        }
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
