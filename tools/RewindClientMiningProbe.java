package net.minecraft.src;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

public final class RewindClientMiningProbe {
    public static void main(String[] args) {
        File directory = new File(args[0]);
        SaveHandler save = new SaveHandler(directory, "ClientMining", true);
        World world = new World(save, "ClientMining", 173L, null);
        List<String> startingOptions = new ArrayList<>();
        Minecraft client = new Minecraft(null, null, null, 854, 480, false) {
            @Override
            public void startWorld(String folder, String name, long seed, RewindGameMode mode, boolean allowCheats) {
                startingOptions.add(mode.label + " " + allowCheats);
            }

            @Override
            public ISaveFormat getSaveLoader() {
                return new SaveFormatOld(directory);
            }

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
        checkCheatDefaults(client);
        require(startingOptions.equals(Collections.singletonList("Creative false")),
                "creation passes the chosen starting mode and cheats override to the world");
        checkChatAndCheats(client, save, controller);
        checkLastUse(world, controller, client.thePlayer, Item.pickaxeSteel, Item.dyePowder.shiftedIndex);
        checkLastUse(world, controller, client.thePlayer, Item.rewindLapisPickaxe, Block.oreLapis.blockID);
        checkLastUse(world, controller, client.thePlayer, Item.pickaxeWood, 0);
        checkLocalModes(client, world, controller, new File(args[0]));
        client.running = false;
        System.out.println("Client mining controller probe passed");
    }

    private static void checkLocalModes(Minecraft client, World world, PlayerControllerSP controller, File output) {
        EntityPlayerSP player = client.thePlayer;
        client.gameSettings = new GameSettings();
        client.playerController = controller;
        player.movementInput = new MovementInput();
        require(client.rewindModes.handleDebugKey(Keyboard.KEY_F3, true)
                && client.rewindModes.handleDebugKey(Keyboard.KEY_F4, true)
                && client.currentScreen instanceof GuiRewindModeSwitcher,
                "F3 and F4 route to the switcher");
        client.displayGuiScreen(null);

        client.thePlayer.sendChatMessage("/gamemode creative");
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

        checkCreativeMovement(client, world, output);

        client.rewindModes.requestMode(RewindGameMode.SPECTATOR);
        checkSpectatorMovement(client);
        EntityPig target = new EntityPig(world);
        target.setPosition(12.5D, 121.0D, 8.5D);
        client.rewindModes.selectCamera(new MovingObjectPosition(target));
        require(client.rewindModes.tickCamera(player, false) && client.renderViewEntity == target,
                "single-player Spectator adopts the target camera");
        player.moveEntityWithHeading(1.0F, 1.0F);
        require(player.posX == target.posX && player.posZ == target.posZ
                && player.motionX == 0.0D && player.motionY == 0.0D && player.motionZ == 0.0D,
                "Following a Spectator camera clears flight momentum");
        client.rewindModes.tickCamera(player, true);
        player.resetPlayerKeyState();
        require(client.renderViewEntity == player && !client.rewindModes.hasCameraTarget(),
                "Sneak detaches the single-player Spectator camera");
        require(!controller.sendBlockRemoved(10, 111, 8, 1) && world.getBlockId(10, 111, 8) == Block.planks.blockID,
                "single-player Spectator cannot destroy blocks");
    }

    private static void checkCreativeMovement(Minecraft client, World world, File output) {
        EntityPlayerSP player = client.thePlayer;
        GameSettings settings = client.gameSettings;
        client.statFileWriter = new StatFileWriter(new Session("MiningProbe", ""), output);
        player.movementInput = new MovementInputFromOptions(settings);
        for (int x = 16; x <= 24; ++x) {
            for (int z = 16; z <= 48; ++z) {
                world.setBlockWithNotify(x, 110, z, Block.stone.blockID);
            }
        }
        player.setPositionAndRotation(20.5D, 111.0D + player.yOffset, 20.5D, 0.0F, 0.0F);
        tickMovement(player, 2);
        require(player.onGround, "Creative movement probe starts on solid ground");

        int forward = settings.keyBindForward.keyCode;
        int sprint = settings.keyBindCreativeSprint.keyCode;
        int jump = settings.keyBindJump.keyCode;
        int sneak = settings.keyBindSneak.keyCode;
        player.handleKeyPress(forward, true);
        double firstWalkStep = tickMovement(player, 1);
        double walkSpeed = tickMovement(player, 10);
        require(firstWalkStep > 0.0D && firstWalkStep < walkSpeed && walkSpeed < 0.21D,
                "Creative walking starts immediately and eases toward its slower speed");

        player.handleKeyPress(sprint, true);
        double sprintSpeed = tickMovement(player, 10);
        require(sprintSpeed > walkSpeed * 1.3D && sprintSpeed < 0.33D,
                "Grounded Creative sprint is noticeably faster than walking at a controlled speed");
        player.handleKeyPress(forward, false);
        double releaseZ = player.posZ;
        require(tickMovement(player, 4) < 0.005D && player.posZ - releaseZ < 0.1D,
                "Grounded Creative movement stops quickly on key release");
        player.handleKeyPress(forward, true);
        tickMovement(player, 10);

        player.handleKeyPress(jump, true);
        tickMovement(player, 1);
        player.handleKeyPress(jump, false);
        double beforeTakeoff = tickMovement(player, 1);
        player.handleKeyPress(jump, true);
        double takeoffY = player.posY;
        double takeoffSpeed = tickMovement(player, 1);
        double firstAscent = player.posY - takeoffY;
        require(player.rewindIsFlying() && !player.noClip && firstAscent > 0.0D && firstAscent < 0.14D
                && Math.abs(takeoffSpeed - beforeTakeoff) < 0.06D,
                "Creative flight starts smoothly when double-tapping Jump (flying=" + player.rewindIsFlying()
                        + ", ascent=" + firstAscent + ", before=" + beforeTakeoff + ", after=" + takeoffSpeed + ")");
        tickMovement(player, 7);
        double flightSpeed = tickMovement(player, 1);
        require(flightSpeed > sprintSpeed && flightSpeed < 0.34D, "Creative flight sprint stays at a controlled speed");

        player.handleKeyPress(jump, false);
        double releaseY = player.posY;
        tickMovement(player, 4);
        require(player.posY - releaseY < 0.06D && player.motionY == 0.0D,
                "Releasing Jump quickly stops vertical movement");
        int left = settings.keyBindLeft.keyCode;
        player.handleKeyPress(forward, false);
        player.handleKeyPress(left, true);
        double turnX = player.posX;
        tickMovement(player, 1);
        require(player.posX > turnX && player.posX - turnX < flightSpeed,
                "Creative flight strafing responds on the first tick and eases into the turn");
        player.handleKeyPress(left, false);
        player.handleKeyPress(forward, true);
        tickMovement(player, 8);

        player.handleKeyPress(sneak, true);
        double descentY = player.posY;
        tickMovement(player, 1);
        require(player.posY < descentY && descentY - player.posY < 0.14D,
                "Creative descent eases in on the first tick");
        double landingSpeed = 0.0D;
        for (int i = 0; i < 40 && player.rewindIsFlying(); ++i) {
            landingSpeed = tickMovement(player, 1);
        }
        require(player.onGround && !player.rewindIsFlying(), "Descending onto solid ground ends Creative flight");
        player.handleKeyPress(sneak, false);
        double afterLanding = tickMovement(player, 1);
        require(afterLanding > walkSpeed * 1.3D && Math.abs(afterLanding - landingSpeed) < 0.06D,
                "Holding Sprint through landing immediately resumes grounded sprinting without a speed jump");
        require(Math.abs(tickMovement(player, 8) - sprintSpeed) < 0.01D,
                "Grounded sprint settles back to its normal speed after landing");

        client.rewindModes.requestMode(RewindGameMode.SURVIVAL);
        double survivalSprint = tickMovement(player, 10);
        player.handleKeyPress(sprint, false);
        require(Math.abs(tickMovement(player, 10) - survivalSprint) < 0.01D,
                "Creative Sprint has no effect on Survival movement");
    }

    private static void checkSpectatorMovement(Minecraft client) {
        EntityPlayerSP player = client.thePlayer;
        GameSettings settings = client.gameSettings;
        player.resetPlayerKeyState();
        player.setPositionAndRotation(20.5D, 120.0D, 20.5D, 0.0F, 0.0F);

        int forward = settings.keyBindForward.keyCode;
        int left = settings.keyBindLeft.keyCode;
        int jump = settings.keyBindJump.keyCode;
        int sneak = settings.keyBindSneak.keyCode;
        player.handleKeyPress(forward, true);
        double firstStep = tickMovement(player, 1);
        double speed = tickMovement(player, 8);
        require(firstStep > 0.0D && firstStep < speed && Math.abs(speed - client.rewindModes.spectatorFlightSpeed()) < 0.01D,
                "Spectator flight starts immediately and eases toward the selected speed");

        require(client.rewindModes.handleScroll(120), "Scroll adjusts Spectator flight speed");
        double scrollStep = tickMovement(player, 1);
        double newSpeed = tickMovement(player, 8);
        require(speed < scrollStep && scrollStep < newSpeed && newSpeed > speed + 0.04D,
                "Spectator eases into a new speed after scrolling");

        player.handleKeyPress(forward, false);
        player.handleKeyPress(left, true);
        double beforeTurn = player.posX;
        double turnForward = tickMovement(player, 1);
        require(player.posX > beforeTurn && player.posX - beforeTurn < newSpeed
                && turnForward > 0.0D && turnForward < newSpeed,
                "Spectator strafe eases through the change of direction");
        player.handleKeyPress(left, false);

        player.handleKeyPress(jump, true);
        double beforeAscent = player.posY;
        tickMovement(player, 1);
        require(player.posY > beforeAscent && player.posY - beforeAscent < client.rewindModes.spectatorVerticalSpeed(),
                "Spectator ascent eases in");
        tickMovement(player, 8);
        player.handleKeyPress(jump, false);
        player.handleKeyPress(sneak, true);
        double beforeDescent = player.posY;
        tickMovement(player, 1);
        require(player.posY < beforeDescent && beforeDescent - player.posY < client.rewindModes.spectatorVerticalSpeed(),
                "Spectator descent reverses vertical movement smoothly");
        tickMovement(player, 8);
        player.handleKeyPress(sneak, false);
        tickMovement(player, 5);
        require(player.motionX == 0.0D && player.motionY == 0.0D && player.motionZ == 0.0D,
                "Spectator comes to a full stop after the controls are released");

        player.handleKeyPress(forward, true);
        tickMovement(player, 1);
    }

    private static double tickMovement(EntityPlayerSP player, int ticks) {
        for (int i = 1; i < ticks; ++i) {
            player.onLivingUpdate();
        }
        double previousZ = player.posZ;
        player.onLivingUpdate();
        return player.posZ - previousZ;
    }

    private static void checkCheatDefaults(Minecraft client) {
        GuiRewindCreateWorld create = new GuiRewindCreateWorld(null);
        create.setWorldAndResolution(client, 320, 240);
        GuiButton cheats = button(create, "Allow Cheats: Off");
        create.actionPerformed(button(create, "Creative"));
        require(cheats.displayString.endsWith("On"), "Creative defaults to cheats on");
        create.actionPerformed(button(create, "Survival"));
        require(cheats.displayString.endsWith("Off"), "Survival defaults to cheats off");
        create.actionPerformed(button(create, "Creative"));
        create.actionPerformed(cheats);
        create.actionPerformed(button(create, "Survival"));
        create.actionPerformed(button(create, "Creative"));
        require(cheats.displayString.endsWith("Off"), "manual override survives mode changes");
        create.actionPerformed(button(create, "World Options..."));
        create.actionPerformed(button(create, "Done"));
        button(create, "Allow Cheats: Off");
        create.actionPerformed(button(create, StringTranslate.getInstance().translateKey("selectWorld.create")));
        create.onGuiClosed();
    }

    private static GuiButton button(GuiScreen screen, String label) {
        for (Object control : screen.controlList) {
            GuiButton button = (GuiButton) control;
            if (label.equals(button.displayString)) {
                return button;
            }
        }
        throw new AssertionError("Missing world creation button " + label);
    }

    private static void checkChatAndCheats(Minecraft client, SaveHandler save, PlayerControllerSP controller) {
        List<String> messages = new ArrayList<>();
        client.ingameGUI = new GuiIngame(client) {
            @Override
            public void addChatMessage(String message) {
                messages.add(message);
            }
        };
        client.gameSettings = new GameSettings();
        client.playerController = controller;
        GuiChat chat = new GuiChat();
        chat.setWorldAndResolution(client, 320, 240);
        client.displayGuiScreen(chat);
        chat.message = "   ";
        chat.keyTyped('\n', Keyboard.KEY_RETURN);
        require(messages.isEmpty(), "blank chat is discarded");
        chat.message = "Hello world";
        chat.keyTyped('\n', Keyboard.KEY_RETURN);
        require(chat.message.isEmpty() && client.currentScreen == chat
                && messages.equals(Collections.singletonList("<MiningProbe> Hello world")),
                "sending chat logs the player name and clears the open input");

        World world = client.theWorld;
        require(!new WorldInfo(new NBTTagCompound()).rewindAllowsCheats(), "legacy worlds default to cheats off");
        client.thePlayer.sendChatMessage("/gamemode creative");
        require(messages.contains("Cheats are disabled in this world"), "disabled commands produce chat feedback");
        require(!client.rewindModes.requestMode(RewindGameMode.CREATIVE)
                && client.thePlayer.rewindMode() == RewindGameMode.SURVIVAL, "disabled world rejects direct mode changes");
        client.rewindModes.handleDebugKey(Keyboard.KEY_F3, true);
        client.rewindModes.handleDebugKey(Keyboard.KEY_F4, true);
        require(client.currentScreen == chat, "disabled world keeps switcher closed");
        client.rewindModes.handleDebugKey(Keyboard.KEY_F3, false);

        world.getWorldInfo().rewindSetAllowCheats(true);
        save.saveWorldInfo(world.getWorldInfo());
        require(save.loadWorldInfo().rewindAllowsCheats()
                && new WorldInfo(world.getWorldInfo()).rewindAllowsCheats(),
                "allow cheats survives save/reopen and dimension copying");
        client.thePlayer.sendChatMessage("/give rewind:slime_block 2");
        require(client.thePlayer.inventory.getStackInSlot(0).itemID == Block.rewindSlimeBlock.blockID
                && client.thePlayer.inventory.getStackInSlot(0).stackSize == 2,
                "give resolves a registered block key to its legacy inventory item");
        client.thePlayer.inventory.setInventorySlotContents(0, null);
        world.getChunkFromBlockCoords(0, 0);
        world.getChunkFromBlockCoords(0, 16);
        world.getChunkFromBlockCoords(16, 0);
        world.getChunkFromBlockCoords(16, 16);
        world.setWorldTime(50000L);
        world.setBlockWithNotify(8, 100, 8, Block.oreRedstoneGlowing.blockID);
        world.scheduleBlockUpdate(8, 100, 8, Block.oreRedstoneGlowing.blockID, 2);
        client.thePlayer.sendChatMessage("/time set night");
        require(world.getWorldTime() == 13000L, "time command updates the world clock");
        world.setWorldTime(13001L);
        world.TickUpdates(false);
        require(world.getBlockId(8, 100, 8) == Block.oreRedstoneGlowing.blockID, "time changes preserve pending tick delays");
        world.setWorldTime(13002L);
        world.TickUpdates(false);
        require(world.getBlockId(8, 100, 8) == Block.oreRedstone.blockID, "pending block ticks run on the adjusted clock");
        client.thePlayer.setPosition(8.5D, 100.0D, 8.5D);
        int entities = world.loadedEntityList.size();
        client.thePlayer.sendChatMessage("/summon pig");
        require(world.loadedEntityList.size() == entities + 1
                && world.loadedEntityList.get(entities) instanceof EntityPig, "summon adds the requested mob");
        client.thePlayer.sendChatMessage("/help summon");
        client.thePlayer.sendChatMessage("/summon");
        client.thePlayer.sendChatMessage("/bogus");
        require(messages.get(messages.size() - 2).startsWith("Usage:")
                && messages.get(messages.size() - 1).startsWith("Unknown command"),
                "invalid and unknown commands report errors in chat");
        chat.onGuiClosed();
        client.displayGuiScreen(null);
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
