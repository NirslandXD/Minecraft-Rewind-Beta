package net.minecraft.src;

import java.util.Random;
import org.lwjgl.input.Keyboard;

public final class GuiRewindCreateWorld extends GuiScreen {
   private static final int CREATE = 0;
   private static final int CANCEL = 1;
   private static final int OPTIONS = 2;
   private static final int CHEATS = 3;
   private static final int FIRST_MODE = 10;
   private static final int PANEL_WIDTH = 248;
   private static final int PANEL_HEIGHT = 188;
   private final GuiScreen parent;
   private final RewindGameMode[] modes = RewindGameMode.values();
   private RewindGameMode startingMode = RewindGameMode.SURVIVAL;
   private boolean allowCheats;
   private boolean cheatsManuallySet;
   private GuiTextField name;
   private GuiTextField seed;
   private GuiButton create;
   private GuiButton cheats;
   private boolean options;
   private boolean creating;
   private String folderName;
   private int left;
   private int top;

   public GuiRewindCreateWorld(GuiScreen guiScreen1) {
      this.parent = guiScreen1;
   }

   @Override
   public void initGui() {
      StringTranslate var1 = StringTranslate.getInstance();
      this.left = (this.width - 248) / 2;
      this.top = (this.height - 188) / 2;
      String var2 = this.name == null ? var1.translateKey("selectWorld.newWorld") : this.name.getText();
      String var3 = this.seed == null ? "" : this.seed.getText();
      this.name = this.newField(var2);
      this.seed = this.newField(var3);
      Keyboard.enableRepeatEvents(true);
      this.updateControls();
   }

   private GuiTextField newField(String string1) {
      GuiTextField var2 = new GuiTextField(this, this.fontRenderer, this.left + 14, this.top + 50, 220, 20, string1);
      var2.setMaxStringLength(32);
      return var2;
   }

   private void updateControls() {
      this.name.setFocused(!this.options);
      this.seed.setFocused(this.options);
      this.controlList.clear();
      StringTranslate var1 = StringTranslate.getInstance();
      String var2 = this.options ? "Done" : var1.translateKey("selectWorld.create");
      this.create = this.addButton(0, var2, 116, 158, 118);
      this.addButton(1, this.options ? "Back" : var1.translateKey("gui.cancel"), 14, 158, 90);
      if (!this.options) {
         for (int var3 = 0; var3 < this.modes.length; var3++) {
            this.addButton(10 + var3, this.modes[var3].label, 14 + var3 * 74, 98, 72);
         }

         this.addButton(2, "World Options...", 14, 135, 112);
         this.cheats = this.addButton(CHEATS, this.cheatsLabel(), 130, 135, 104);
      }

      this.updateFolder();
   }

   private GuiButton addButton(int i1, String string2, int i3, int i4, int i5) {
      GuiButton var6 = new GuiButton(i1, this.left + i3, this.top + i4, i5, 20, string2);
      this.controlList.add(var6);
      return var6;
   }

   private void updateFolder() {
      String var1 = this.name.getText().trim();
      this.create.enabled = this.options || !var1.isEmpty();

      for (char var5 : ChatAllowedCharacters.allowedCharactersArray) {
         var1 = var1.replace(var5, '_');
      }

      while (var1.endsWith(".")) {
         var1 = var1.substring(0, var1.length() - 1);
      }

      if (var1.isEmpty()) {
         var1 = "World";
      }

      if (var1.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\\..*)?")) {
         var1 = "_" + var1;
      }

      this.folderName = GuiCreateWorld.generateUnusedFolderName(this.mc.getSaveLoader(), var1);
   }

   @Override
   public void updateScreen() {
      this.activeField().updateCursorCounter();
   }

   @Override
   public void onGuiClosed() {
      Keyboard.enableRepeatEvents(false);
   }

   @Override
   protected void actionPerformed(GuiButton var1) {
      if (var1.enabled) {
         if (var1.id == 1 && !this.options) {
            this.mc.displayGuiScreen(this.parent);
         } else if (var1.id == 2 || this.options && (var1.id == 0 || var1.id == 1)) {
            this.options = !this.options;
            this.updateControls();
         } else if (var1.id == CHEATS) {
            this.allowCheats = !this.allowCheats;
            this.cheatsManuallySet = true;
            this.cheats.displayString = this.cheatsLabel();
         } else if (var1.id >= FIRST_MODE) {
            this.startingMode = this.modes[var1.id - FIRST_MODE];
            if (!this.cheatsManuallySet) {
               this.allowCheats = this.startingMode == RewindGameMode.CREATIVE;
               this.cheats.displayString = this.cheatsLabel();
            }
         } else if (var1.id == 0 && !this.creating) {
            this.updateFolder();
            this.creating = true;
            this.mc.displayGuiScreen(null);
            this.mc.playerController = new PlayerControllerSP(this.mc);
            this.mc.startWorld(this.folderName, this.name.getText().trim(),
               resolveSeed(this.seed.getText(), new Random()), this.startingMode, this.allowCheats);
            this.mc.displayGuiScreen(null);
         }
      }
   }

   private String cheatsLabel() {
      return this.allowCheats ? "Allow Cheats: On" : "Allow Cheats: Off";
   }

   static long resolveSeed(String string0, Random random1) {
      if (!string0.isEmpty()) {
         try {
            long var2 = Long.parseLong(string0);
            if (var2 != 0L) {
               return var2;
            }
         } catch (NumberFormatException var4) {
            return string0.hashCode();
         }
      }

      return random1.nextLong();
   }

   @Override
   protected void keyTyped(char var1, int var2) {
      if (var2 == 1) {
         if (this.options) {
            this.options = false;
            this.updateControls();
         } else {
            this.mc.displayGuiScreen(this.parent);
         }
      } else if (var2 != 28 && var2 != 156) {
         this.activeField().textboxKeyTyped(var1, var2);
         if (!this.options) {
            this.updateFolder();
         }
      } else {
         this.actionPerformed(this.create);
      }
   }

   @Override
   protected void mouseClicked(int var1, int var2, int var3) {
      if (var3 == 0) {
         this.activeField().mouseClicked(var1, var2, var3);
         super.mouseClicked(var1, var2, var3);
      }
   }

   private GuiTextField activeField() {
      return this.options ? this.seed : this.name;
   }

   private String modeDescription() {
      switch (this.startingMode) {
         case CREATIVE:
            return "Fly, build freely, and use unlimited items.";
         case SPECTATOR:
            return "Explore freely without interacting.";
         default:
            return "Gather resources, build, and survive.";
      }
   }

   @Override
   public void drawScreen(int var1, int var2, float var3) {
      StringTranslate var4 = StringTranslate.getInstance();
      this.drawDefaultBackground();
      this.drawCenteredString(
         this.fontRenderer, this.options ? "World Options" : var4.translateKey("selectWorld.create"), this.width / 2, this.top + 13, 16777215
      );
      this.drawString(this.fontRenderer, this.options ? "World Seed" : "World Name", this.left + 14, this.top + 37, 10526880);
      this.activeField().drawTextBox();
      if (this.options) {
         this.drawString(this.fontRenderer, "Leave blank for a random seed.", this.left + 14, this.top + 79, 10526880);
      } else {
         String var5 = "Save folder: " + this.folderName;
         if (this.fontRenderer.getStringWidth(var5) > 220) {
            String var6 = var5;

            while (this.fontRenderer.getStringWidth(var6 + "...") > 220) {
               var6 = var6.substring(0, var6.length() - 1);
            }

            var5 = var6 + "...";
         }

         this.drawString(this.fontRenderer, var5, this.left + 14, this.top + 74, 10526880);
         this.drawString(this.fontRenderer, "Game Mode: " + this.startingMode.label, this.left + 14, this.top + 87, 10526880);
         this.drawString(this.fontRenderer, this.modeDescription(), this.left + 14, this.top + 121, 10526880);
      }

      super.drawScreen(var1, var2, var3);
   }
}
