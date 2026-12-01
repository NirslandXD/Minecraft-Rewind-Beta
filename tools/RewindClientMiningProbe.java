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
