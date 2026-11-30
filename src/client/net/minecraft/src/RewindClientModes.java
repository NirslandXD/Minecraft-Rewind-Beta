package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

public final class RewindClientModes {
    private final Minecraft mc;
    private RewindGameMode previousMode = RewindGameMode.CREATIVE;
    private int cameraId = -1;
    private Entity localCamera;
    private Entity camera;
    private boolean previousThirdPerson;
    private boolean f3Pressed;
    private boolean usedDebugChord;
    private boolean canSwitchOnServer;
    private int flightSpeed = 4;

    public RewindClientModes(Minecraft mc) {
        this.mc = mc;
    }

    private NetClientHandler server() {
        return this.mc.thePlayer instanceof EntityClientPlayerMP
                ? ((EntityClientPlayerMP)this.mc.thePlayer).sendQueue : null;
    }

    public boolean handleDebugKey(int key, boolean pressed) {
        if (key == Keyboard.KEY_F3) {
            if (pressed) {
                if (!this.f3Pressed) {
                    this.f3Pressed = true;
                    this.usedDebugChord = false;
                }
            } else {
                if (this.f3Pressed && !this.usedDebugChord) {
                    this.mc.gameSettings.showDebugInfo = !this.mc.gameSettings.showDebugInfo;
                }
                this.f3Pressed = false;
            }
            return true;
        }

        if (pressed && key == Keyboard.KEY_S && (this.f3Pressed || Keyboard.isKeyDown(Keyboard.KEY_F3))) {
            this.usedDebugChord = true;
        }

        if (pressed && key == Keyboard.KEY_F4 && (this.f3Pressed || Keyboard.isKeyDown(Keyboard.KEY_F3))) {
            this.usedDebugChord = true;
            this.f3Pressed = false;
            if (this.mc.thePlayer.health > 0 && (this.server() == null || this.canSwitchOnServer)) {
                RewindGameMode current = this.mc.thePlayer.rewindMode();
                RewindGameMode initial = this.previousMode != current ? this.previousMode
                        : current == RewindGameMode.SURVIVAL ? RewindGameMode.CREATIVE : RewindGameMode.SURVIVAL;
                this.mc.displayGuiScreen(new GuiRewindModeSwitcher(initial));
            } else {
                this.mc.thePlayer.addChatMessage("Game mode switching requires server operator permission.");
            }
            return true;
        }
        return false;
    }

    void requestMode(RewindGameMode requested) {
        NetClientHandler server = this.server();
        if (server == null) {
            if (this.mc.thePlayer.health > 0) {
                this.applyMode(requested, false);
            }
        } else if (this.canSwitchOnServer) {
            server.addToSendQueue(new PacketRewindMode(PacketRewindMode.SWITCH, requested.id, 0));
        }
    }

    void handleLocalCommand(String input) {
        String[] arguments = input.trim().split("\\s+");
        if (!arguments[0].equalsIgnoreCase("/gamemode")) {
            return;
        }
        RewindGameMode mode = arguments.length == 2 ? RewindGameMode.parse(arguments[1]) : null;
        if (mode == null) {
            this.mc.thePlayer.addChatMessage("Usage: /gamemode <survival|creative|spectator>");
            return;
        }
        this.requestMode(mode);
    }

    private void applyMode(RewindGameMode mode, boolean flying) {
        EntityPlayerSP player = this.mc.thePlayer;
        if (player.rewindMode() != mode) {
            this.previousMode = player.rewindMode();
            this.clearCamera();
            if (player.isPlayerSleeping()) {
                player.wakeUpPlayer(false, true, true);
            }
            this.mc.playerController.resetBlockRemoving();
            player.rewindSetMode(mode);
            this.mc.theWorld.updateAllPlayersSleepingFlag();
            if (this.mc.currentScreen instanceof GuiContainer || this.mc.currentScreen instanceof GuiRewindCreative) {
                this.mc.displayGuiScreen(null);
            }
        }
        if (player.rewindIsFlying() != flying && mode == RewindGameMode.CREATIVE) {
            player.rewindSetFlying(flying);
        }
    }

    void receive(PacketRewindMode packet) {
        if (packet.action == PacketRewindMode.STATE) {
            RewindGameMode mode = RewindGameMode.byId(packet.value);
            if (mode != null) {
                this.canSwitchOnServer = (packet.detail & 1) != 0;
                this.applyMode(mode, (packet.detail & 2) != 0);
            }
        } else if (packet.action == PacketRewindMode.CAMERA && RewindGameMode.isSpectator(this.mc.thePlayer)) {
            if (packet.value == -1) {
                this.clearCamera();
            } else {
                this.cameraId = packet.value;
            }
        }
    }

    public void onWorldChange() {
        this.clearCamera();
        this.canSwitchOnServer = false;
        this.f3Pressed = false;
        this.usedDebugChord = false;
        this.flightSpeed = 4;
        this.previousMode = RewindGameMode.CREATIVE;
    }

    void toggleCreativeFlight(EntityPlayerSP player) {
        boolean fly = !player.rewindIsFlying();
        player.rewindSetFlying(fly);
        player.motionY = 0.0D;
        NetClientHandler server = this.server();
        if (server != null) {
            server.addToSendQueue(new PacketRewindMode(PacketRewindMode.FLIGHT, fly ? 1 : 0, 0));
        }
    }

    public boolean sneakKeyDown() {
        int key = this.mc.gameSettings.keyBindSneak.keyCode;
        return key > Keyboard.KEY_NONE && key < Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(key);
    }

    public boolean handleScroll(int delta) {
        if (!RewindGameMode.isSpectator(this.mc.thePlayer)) {
            return false;
        }
        this.flightSpeed = Math.max(1, Math.min(10, this.flightSpeed + Integer.signum(delta)));
        return true;
    }

    float flightSpeed() {
        return RewindGameMode.isSpectator(this.mc.thePlayer) ? 0.045F + 0.035F * this.flightSpeed : 0.19F;
    }

    int flightSpeedLevel() {
        return this.flightSpeed;
    }

    void giveCreativeItem(ItemStack stack, boolean single) {
        EntityPlayer player = this.mc.thePlayer;
        int slot = player.inventory.currentItem;
        NetClientHandler server = this.server();
        if (server == null) {
            RewindCreativeItems.give(player, stack.itemID, stack.getItemDamage(), slot, single);
        } else {
            int item = (stack.itemID << 8) | stack.getItemDamage();
            server.addToSendQueue(new PacketRewindMode(PacketRewindMode.GIVE, item, slot | (single ? 16 : 0)));
        }
    }

    public void pickCreativeBlock(MovingObjectPosition hit) {
        if (hit == null || hit.typeOfHit != EnumMovingObjectType.TILE) {
            return;
        }
        int id = this.mc.theWorld.getBlockId(hit.blockX, hit.blockY, hit.blockZ);
        int damage = this.mc.theWorld.getBlockMetadata(hit.blockX, hit.blockY, hit.blockZ);
        if (id == 44) {
            damage &= 7;
        } else if (id == 17 || id == 18 || id == 6) {
            damage &= 3;
        }
        if (RewindCreativeItems.variantCount(id) == 1) {
            damage = 0;
        }
        ItemStack stack = RewindCreativeItems.create(id, damage, false);
        if (stack != null) {
            this.giveCreativeItem(stack, false);
        }
    }

    public void selectCamera(MovingObjectPosition hit) {
        if (this.camera != null || this.cameraId != -1 || hit == null || hit.typeOfHit != EnumMovingObjectType.ENTITY) {
            return;
        }
        Entity target = hit.entityHit;
        if (target == this.mc.thePlayer || target.isDead || RewindGameMode.isSpectator(target)) {
            return;
        }
        NetClientHandler server = this.server();
        if (server == null) {
            this.localCamera = target;
        } else {
            server.addToSendQueue(new PacketRewindMode(PacketRewindMode.SPECTATE, target.entityId, 0));
        }
    }

    boolean tickCamera(EntityPlayerSP player, boolean detach) {
        if (!RewindGameMode.isSpectator(player)) {
            return false;
        }
        Entity target = this.cameraId != -1 && player.worldObj instanceof WorldClient
                ? ((WorldClient)player.worldObj).func_709_b(this.cameraId) : this.localCamera;
        if (detach && (this.cameraId != -1 || target != null)) {
            NetClientHandler server = this.server();
            if (server != null) {
                server.addToSendQueue(new PacketRewindMode(PacketRewindMode.SPECTATE, -1, 0));
            }
            this.clearCamera();
            return true;
        }
        if (target == null || target.isDead || target.worldObj != player.worldObj || RewindGameMode.isSpectator(target)) {
            if (this.localCamera != null || this.camera != null) {
                this.clearCamera();
            }
            return false;
        }
        if (this.camera == null) {
            this.previousThirdPerson = this.mc.gameSettings.thirdPersonView;
            this.mc.gameSettings.thirdPersonView = false;
        }
        this.camera = target;
        this.mc.renderViewEntity = target instanceof EntityLiving ? (EntityLiving)target : player;
        player.setPosition(target.posX, target.boundingBox.minY + player.yOffset, target.posZ);
        player.rotationYaw = target.rotationYaw;
        player.rotationPitch = target.rotationPitch;
        return true;
    }

    public boolean isCameraTarget(Entity entity) {
        return this.camera == entity;
    }

    public boolean hasCameraTarget() {
        return this.camera != null;
    }

    private void clearCamera() {
        if (this.camera != null) {
            this.mc.gameSettings.thirdPersonView = this.previousThirdPerson;
        }
        this.cameraId = -1;
        this.localCamera = null;
        this.camera = null;
        this.mc.renderViewEntity = this.mc.thePlayer;
    }
}
