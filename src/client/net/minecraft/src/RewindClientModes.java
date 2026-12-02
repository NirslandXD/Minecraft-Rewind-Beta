package net.minecraft.src;

import net.minecraft.client.Minecraft;
import org.lwjgl.input.Keyboard;

public final class RewindClientModes {
   static final String CHEATS_DISABLED = "Cheats are disabled in this world";
   static final float WALK_SPEED = 0.21585903F;
   private static final float CREATIVE_FLIGHT_SPEED = 0.19F;
   private static final float CREATIVE_FLIGHT_SPRINT_SPEED = 0.31F;
   private static final double CREATIVE_FLIGHT_VERTICAL_SPEED = 0.18D;
   private static final float CREATIVE_WALK_SCALE = 0.90F;
   private static final float CREATIVE_SPRINT_SCALE = 1.30F;
   static final double VERTICAL_SPEED = 0.36;
   static final double MAX_SPECTATOR_VERTICAL_SPEED = 0.9;
   static final float MAX_SPECTATOR_SPEED = 2.1778F;
   private static final double FLIGHT_ACCELERATION = 0.55D;
   private static final double FLIGHT_BRAKING = 0.78D;
   private static final double CREATIVE_TAKEOFF_ACCELERATION = 0.35D;
   private static final float SPECTATOR_SCROLL_STEP = 0.054445F;
   private final Minecraft mc;
   private RewindGameMode previousMode = RewindGameMode.CREATIVE;
   private int cameraId = -1;
   private Entity localCamera;
   private Entity camera;
   private boolean previousThirdPerson;
   private boolean f3Pressed;
   private boolean usedDebugChord;
   private boolean canSwitchOnServer;
   private boolean exactCreativeSlots;
   private boolean creativeCursor;
   private boolean inventoryGestures;
   private boolean photoModeDisabled;
   private boolean precisePlacement;
   private float spectatorSpeed = 0.21585903F;

   public RewindClientModes(Minecraft minecraft1) {
      this.mc = minecraft1;
   }

   private NetClientHandler server() {
      return this.mc.thePlayer instanceof EntityClientPlayerMP ? ((EntityClientPlayerMP)this.mc.thePlayer).sendQueue : null;
   }

   public boolean handleDebugKey(int i1, boolean z2) {
      if (i1 == 61) {
         if (z2) {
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
      } else {
         if (z2 && i1 == 31 && (this.f3Pressed || Keyboard.isKeyDown(61))) {
            this.usedDebugChord = true;
         }

         if (z2 && i1 == 62 && (this.f3Pressed || Keyboard.isKeyDown(61))) {
            this.usedDebugChord = true;
            this.f3Pressed = false;
            if (!this.canRequestMode()) {
               this.mc.thePlayer.addChatMessage(this.server() == null
                  ? CHEATS_DISABLED : "Game mode switching requires server operator permission.");
            } else if (this.mc.thePlayer.health > 0) {
               RewindGameMode var3 = this.mc.thePlayer.rewindMode();
               RewindGameMode var4 = this.previousMode != var3
                  ? this.previousMode
                  : (var3 == RewindGameMode.SURVIVAL ? RewindGameMode.CREATIVE : RewindGameMode.SURVIVAL);
               this.mc.displayGuiScreen(new GuiRewindModeSwitcher(var4));
            }

            return true;
         } else {
            return false;
         }
      }
   }

   boolean localCheatsEnabled() {
      return this.mc.theWorld != null && !this.mc.theWorld.multiplayerWorld
         && this.mc.theWorld.getWorldInfo().rewindAllowsCheats();
   }

   private boolean canRequestMode() {
      return this.server() == null ? this.localCheatsEnabled() : this.canSwitchOnServer;
   }

   boolean requestMode(RewindGameMode mode) {
      if (!this.canRequestMode() || this.mc.thePlayer == null || this.mc.thePlayer.health <= 0) {
         return false;
      }
      NetClientHandler server = this.server();
      if (server == null) {
         this.applyMode(mode, false);
      } else {
         server.addToSendQueue(new PacketRewindMode(1, mode.id, 0));
      }
      return true;
   }

   void handleLocalChat(String message) {
      String text = message.trim();
      if (text.isEmpty()) {
         return;
      }
      if (!text.startsWith("/")) {
         this.mc.ingameGUI.addChatMessage("<" + this.mc.thePlayer.username + "> " + text);
      } else {
         RewindLocalCommands.execute(this.mc, text);
      }
   }

   private void applyMode(RewindGameMode rewindGameMode1, boolean z2) {
      EntityPlayerSP var3 = this.mc.thePlayer;
      if (var3.rewindMode() != rewindGameMode1) {
         this.previousMode = var3.rewindMode();
         this.clearCamera();
         if (var3.isPlayerSleeping()) {
            var3.wakeUpPlayer(false, true, true);
         }

         this.mc.playerController.resetBlockRemoving();
         var3.rewindSetMode(rewindGameMode1);
         this.mc.theWorld.updateAllPlayersSleepingFlag();
         if (this.mc.currentScreen instanceof GuiContainer || this.mc.currentScreen instanceof GuiRewindCreative) {
            this.mc.displayGuiScreen(null);
         }
      }

      if (var3.rewindIsFlying() != z2 && rewindGameMode1 == RewindGameMode.CREATIVE) {
         var3.rewindSetFlying(z2);
      }
   }

   void receive(PacketRewindMode packetRewindMode1) {
      if (packetRewindMode1.action == 0) {
         RewindGameMode var2 = RewindGameMode.byId(packetRewindMode1.value);
         if (var2 != null) {
            this.canSwitchOnServer = (packetRewindMode1.detail & 1) != 0;
            this.exactCreativeSlots = (packetRewindMode1.detail & 4) != 0;
            this.creativeCursor = (packetRewindMode1.detail & 8) != 0;
            this.inventoryGestures = (packetRewindMode1.detail & PacketRewindMode.INVENTORY_GESTURES_CAPABILITY) != 0;
            this.photoModeDisabled = (packetRewindMode1.detail & PacketRewindMode.PHOTO_MODE_DISABLED) != 0;
            this.precisePlacement = (packetRewindMode1.detail & PacketRewindMode.PRECISE_PLACEMENT_CAPABILITY) != 0;
            this.applyMode(var2, (packetRewindMode1.detail & 2) != 0);
         }
      } else if (packetRewindMode1.action == 5 && RewindGameMode.isSpectator(this.mc.thePlayer)) {
         if (packetRewindMode1.value == -1) {
            this.clearCamera();
         } else {
            this.cameraId = packetRewindMode1.value;
         }
      }
   }

   boolean supportsPrecisePlacement() {
      return this.precisePlacement;
   }

   public boolean isPhotoModeDisabled() {
      return this.photoModeDisabled;
   }

   public void onWorldChange() {
      this.clearCamera();
      this.canSwitchOnServer = false;
      this.exactCreativeSlots = false;
      this.creativeCursor = false;
      this.inventoryGestures = false;
      this.photoModeDisabled = false;
      this.precisePlacement = false;
      this.f3Pressed = false;
      this.usedDebugChord = false;
      this.spectatorSpeed = 0.21585903F;
      this.previousMode = RewindGameMode.CREATIVE;
   }

   void toggleCreativeFlight(EntityPlayerSP entityPlayerSP1) {
      boolean var2 = !entityPlayerSP1.rewindIsFlying();
      entityPlayerSP1.rewindSetFlying(var2);
      if (var2) {
         entityPlayerSP1.motionY = 0.0D;
      }
      NetClientHandler var3 = this.server();
      if (var3 != null) {
         var3.addToSendQueue(new PacketRewindMode(2, var2 ? 1 : 0, 0));
      }
   }

   public boolean sneakKeyDown() {
      int var1 = this.mc.gameSettings.keyBindSneak.keyCode;
      return var1 > 0 && var1 < 256 && Keyboard.isKeyDown(var1);
   }

   public boolean handleScroll(int i1) {
      if (!RewindGameMode.isSpectator(this.mc.thePlayer)) {
         return false;
      } else {
         float var2 = Integer.signum(i1) * 0.054445F;
         this.spectatorSpeed = Math.max(0.054445F, Math.min(2.1778F, this.spectatorSpeed + var2));
         return true;
      }
   }

   float spectatorFlightSpeed() {
      return this.spectatorSpeed;
   }

   double spectatorVerticalSpeed() {
      double speedRatio = Math.max(0.0, (double)((this.spectatorSpeed - WALK_SPEED) / 1.9619409F));
      return VERTICAL_SPEED + speedRatio * 0.54;
   }

   private boolean creativeSprintDown(EntityPlayerSP player) {
      if (!Keyboard.isCreated()) {
         return player.movementInput.rewindSprint;
      }
      int key = this.mc.gameSettings.keyBindCreativeSprint.keyCode;
      return this.mc.inGameHasFocus && key > Keyboard.KEY_NONE && key < Keyboard.KEYBOARD_SIZE
         && (Keyboard.isKeyDown(key) || key == Keyboard.KEY_LCONTROL && Keyboard.isKeyDown(Keyboard.KEY_RCONTROL));
   }

   float prepareCreativeTravel(EntityPlayerSP player, float strafe, float forward, float acceleration) {
      if (player.onGround && !player.isInWater() && !player.handleLavaMovement()) {
         if (strafe == 0.0F && forward == 0.0F) {
            player.motionX *= 0.40D;
            player.motionZ *= 0.40D;
         } else if (!player.isSneaking() && this.creativeSprintDown(player)) {
            return acceleration * CREATIVE_SPRINT_SCALE;
         }
      }
      return acceleration * CREATIVE_WALK_SCALE;
   }

   static float creativeTravelDrag(EntityPlayerSP player) {
      if (player.isInWater()) {
         return 0.8F;
      }
      if (player.handleLavaMovement()) {
         return 0.5F;
      }
      if (!player.onGround) {
         return 0.91F;
      }
      int blockId = player.worldObj.getBlockId(MathHelper.floor_double(player.posX),
         MathHelper.floor_double(player.boundingBox.minY) - 1, MathHelper.floor_double(player.posZ));
      return blockId == 0 ? 0.546F : Block.blocksList[blockId].slipperiness * 0.91F;
   }

   boolean moveCreativeFlight(EntityPlayerSP player, float strafe, float forward, boolean continuingFlight) {
      if (!this.canMoveInFlight(player)) {
         return false;
      }
      if (!continuingFlight) {
         // Ground travel stores velocity after applying drag.
         float groundDrag = creativeTravelDrag(player);
         player.motionX /= groundDrag;
         player.motionZ /= groundDrag;
         player.motionY = 0.0D;
      }

      float speed = this.creativeSprintDown(player) ? CREATIVE_FLIGHT_SPRINT_SPEED : CREATIVE_FLIGHT_SPEED;
      double acceleration = continuingFlight ? FLIGHT_ACCELERATION : CREATIVE_TAKEOFF_ACCELERATION;
      moveFreeFlight(player, strafe, forward, speed, CREATIVE_FLIGHT_VERTICAL_SPEED, acceleration);
      if (player.onGround) {
         this.toggleCreativeFlight(player);
         return true;
      }
      return false;
   }

   void moveSpectatorFlight(EntityPlayerSP player, float strafe, float forward) {
      if (this.canMoveInFlight(player)) {
         moveFreeFlight(player, strafe, forward, this.spectatorFlightSpeed(), this.spectatorVerticalSpeed(), FLIGHT_ACCELERATION);
      }
   }

   private boolean canMoveInFlight(EntityPlayerSP player) {
      player.fallDistance = 0.0F;
      if (this.mc.currentScreen != null || player.health <= 0 || this.hasCameraTarget()) {
         player.motionX = player.motionY = player.motionZ = 0.0D;
         return false;
      }
      return true;
   }

   private static void moveFreeFlight(EntityPlayerSP player, float strafe, float forward, float speed,
         double verticalSpeed, double acceleration) {
      double previousX = player.motionX;
      double previousZ = player.motionZ;
      player.motionX = player.motionZ = 0.0D;
      player.moveFlying(strafe / 0.98F, forward / 0.98F, speed);
      boolean steering = player.motionX != 0.0D || player.motionZ != 0.0D;
      double horizontalResponse = steering ? acceleration : FLIGHT_BRAKING;
      player.motionX = easeFlightSpeed(previousX, player.motionX, horizontalResponse);
      player.motionZ = easeFlightSpeed(previousZ, player.motionZ, horizontalResponse);

      double vertical = ((player.movementInput.jump ? 1 : 0) - (player.movementInput.sneak ? 1 : 0)) * verticalSpeed;
      player.motionY = easeFlightSpeed(player.motionY, vertical, vertical == 0.0D ? FLIGHT_BRAKING : FLIGHT_ACCELERATION);
      if (player.motionY > 0.0D) {
         player.motionY = Math.min(player.motionY, Math.max(0.0D, 256.0D - player.posY));
      } else if (player.motionY < 0.0D) {
         player.motionY = Math.max(player.motionY, Math.min(0.0D, -48.0D - player.posY));
      }

      player.moveEntity(player.motionX, player.motionY, player.motionZ);
   }

   private static double easeFlightSpeed(double current, double target, double response) {
      double speed = current + (target - current) * response;
      return Math.abs(speed) < 0.005D ? 0.0D : speed;
   }

   boolean supportsInventoryGestures() {
      return this.server() == null || this.inventoryGestures;
   }

   boolean supportsCreativeCursor() {
      return this.server() == null || this.creativeCursor;
   }

   void setCreativeCursor(ItemStack itemStack1) {
      EntityPlayerSP var2 = this.mc.thePlayer;
      int var3 = itemStack1 == null ? 0 : itemStack1.itemID << 8 | itemStack1.getItemDamage();
      int var4 = itemStack1 == null ? 0 : itemStack1.stackSize;
      if (RewindCreativeItems.setCursor(var2, var3 >>> 8, var3 & 0xFF, var4)) {
         NetClientHandler var5 = this.server();
         if (var5 != null) {
            var5.addToSendQueue(new PacketRewindMode(6, var3, var4));
         }
      }
   }

   boolean setCreativeSlot(int i1, ItemStack itemStack2, int i3) {
      EntityPlayerSP var4 = this.mc.thePlayer;
      int var5 = itemStack2 == null ? 0 : itemStack2.itemID;
      int var6 = itemStack2 == null ? 0 : itemStack2.getItemDamage();
      NetClientHandler var7 = this.server();
      if (var7 == null) {
         return RewindCreativeItems.setSlot(var4, var5, var6, i1, i3);
      } else {
         int var8;
         if (this.exactCreativeSlots) {
            var8 = 4096 | i3 << 4 | i1;
         } else {
            if (itemStack2 == null || i3 != 1 && i3 != itemStack2.getMaxStackSize()) {
               return false;
            }

            var8 = i1 | (i3 == 1 ? 16 : 0);
         }

         var7.addToSendQueue(new PacketRewindMode(3, var5 << 8 | var6, var8));
         return true;
      }
   }

   public void pickCreativeBlock(MovingObjectPosition movingObjectPosition1) {
      if (movingObjectPosition1 != null && movingObjectPosition1.typeOfHit == EnumMovingObjectType.TILE) {
         int var2 = this.mc.theWorld.getBlockId(movingObjectPosition1.blockX, movingObjectPosition1.blockY, movingObjectPosition1.blockZ);
         int var3 = this.mc.theWorld.getBlockMetadata(movingObjectPosition1.blockX, movingObjectPosition1.blockY, movingObjectPosition1.blockZ);
         if (var2 == 44) {
            var3 &= 7;
         } else if (var2 == 17 || var2 == 18 || var2 == 6) {
            var3 &= 3;
         }

         if (RewindCreativeItems.variantCount(var2) == 1) {
            var3 = 0;
         }

         ItemStack var4 = RewindCreativeItems.create(var2, var3, false);
         if (var4 != null) {
            this.setCreativeSlot(this.mc.thePlayer.inventory.currentItem, var4, var4.stackSize);
         }
      }
   }

   public void selectCamera(MovingObjectPosition movingObjectPosition1) {
      if (this.camera == null && this.cameraId == -1 && movingObjectPosition1 != null && movingObjectPosition1.typeOfHit == EnumMovingObjectType.ENTITY) {
         Entity var2 = movingObjectPosition1.entityHit;
         if (var2 != this.mc.thePlayer && !var2.isDead && !RewindGameMode.isSpectator(var2)) {
            NetClientHandler var3 = this.server();
            if (var3 == null) {
               this.localCamera = var2;
            } else {
               var3.addToSendQueue(new PacketRewindMode(4, var2.entityId, 0));
            }
         }
      }
   }

   boolean tickCamera(EntityPlayerSP entityPlayerSP1, boolean z2) {
      if (!RewindGameMode.isSpectator(entityPlayerSP1)) {
         return false;
      } else {
         Entity var3 = this.cameraId != -1 && entityPlayerSP1.worldObj instanceof WorldClient
            ? ((WorldClient)entityPlayerSP1.worldObj).func_709_b(this.cameraId)
            : this.localCamera;
         if (!z2 || this.cameraId == -1 && var3 == null) {
            if (var3 != null && !var3.isDead && var3.worldObj == entityPlayerSP1.worldObj && !RewindGameMode.isSpectator(var3)) {
               if (this.camera == null) {
                  this.previousThirdPerson = this.mc.gameSettings.thirdPersonView;
                  this.mc.gameSettings.thirdPersonView = false;
               }

               this.camera = var3;
               this.mc.renderViewEntity = (EntityLiving)(var3 instanceof EntityLiving ? (EntityLiving)var3 : entityPlayerSP1);
               entityPlayerSP1.setPosition(var3.posX, var3.boundingBox.minY + entityPlayerSP1.yOffset, var3.posZ);
               entityPlayerSP1.rotationYaw = var3.rotationYaw;
               entityPlayerSP1.rotationPitch = var3.rotationPitch;
               return true;
            } else {
               if (this.localCamera != null || this.camera != null) {
                  this.clearCamera();
               }

               return false;
            }
         } else {
            NetClientHandler var4 = this.server();
            if (var4 != null) {
               var4.addToSendQueue(new PacketRewindMode(4, -1, 0));
            }

            this.clearCamera();
            return true;
         }
      }
   }

   public boolean isCameraTarget(Entity entity1) {
      return this.camera == entity1;
   }

   public boolean hasCameraTarget() {
      return this.camera != null;
   }

   void clearCamera() {
      if (this.camera != null) {
         this.mc.gameSettings.thirdPersonView = this.previousThirdPerson;
      }

      this.cameraId = -1;
      this.localCamera = null;
      this.camera = null;
      this.mc.renderViewEntity = this.mc.thePlayer;
   }
}
