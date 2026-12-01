package net.minecraft.src;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

public final class GuiRewindModeSwitcher extends GuiScreen {
   private final RewindGameMode[] modes = RewindGameMode.values();
   private int selected;

   GuiRewindModeSwitcher(RewindGameMode rewindGameMode1) {
      this.selected = rewindGameMode1.ordinal();
   }

   @Override
   public void updateScreen() {
      if (!Keyboard.isKeyDown(61)) {
         this.mc.rewindModes.requestMode(this.modes[this.selected]);
         this.mc.displayGuiScreen(null);
      }
   }

   @Override
   protected void keyTyped(char var1, int var2) {
      if (var2 == 62 || var2 == 205) {
         this.selected = (this.selected + 1) % this.modes.length;
      } else if (var2 == 203) {
         this.selected = (this.selected + this.modes.length - 1) % this.modes.length;
      } else if (var2 == 1) {
         this.mc.displayGuiScreen(null);
      }
   }

   @Override
   public void drawScreen(int var1, int var2, float var3) {
      int var4 = this.width / 2 - 88;
      int var5 = this.height / 2 - 36;
      this.mc.renderEngine.bindTexture(this.mc.renderEngine.getTexture("/gui/container.png"));
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
      this.drawTexturedModalRect(var4, var5, 0, 0, 176, 17);

      for (byte var6 = 17; var6 < 65; var6 += 12) {
         this.drawTexturedModalRect(var4, var5 + var6, 0, 126, 176, 12);
      }

      this.drawTexturedModalRect(var4, var5 + 65, 0, 215, 176, 7);
      this.fontRenderer.drawString("Game Mode", var4 + 8, var5 + 6, 4210752);

      for (int var8 = 0; var8 < this.modes.length; var8++) {
         GuiButton var7 = (GuiButton)this.controlList.get(var8);
         var7.drawButton(this.mc, var8 == this.selected ? var7.xPosition : var1, var8 == this.selected ? var7.yPosition : var2);
      }

      this.drawHint("F4: Cycle", var5 + 49);
      this.drawHint("Release F3 to apply", var5 + 59);
   }

   private void drawHint(String string1, int i2) {
      this.fontRenderer.drawString(string1, (this.width - this.fontRenderer.getStringWidth(string1)) / 2, i2, 4210752);
   }

   @Override
   public void initGui() {
      for (int var1 = 0; var1 < this.modes.length; var1++) {
         this.controlList.add(new GuiButton(var1, this.width / 2 - 82 + var1 * 55, this.height / 2 - 10, 54, 20, this.modes[var1].label));
      }
   }

   @Override
   protected void actionPerformed(GuiButton var1) {
      this.selected = var1.id;
   }

   @Override
   public boolean doesGuiPauseGame() {
      return false;
   }
}
