package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

public final class GuiRewindCreative extends GuiInventory {
   private static final String TEXTURE = "/rewind/bhcreative_inventory.png";
   private static final int WIDTH = 176;
   private static final int HEIGHT = 166;
   private static final int CELL = 18;
   private static final int COLUMNS = 8;
   private static final int ROWS = 7;
   private static final int GRID_X = 8;
   private static final int GRID_Y = 14;
   private static final int HOTBAR_Y = 142;
   private static final int TAB_X = 4;
   private static final int TAB_Y = -21;
   private static final int SIDE_TAB_X = 173;
   private static final int CREATIVE_TAB_Y = 114;
   private static final int INVENTORY_TAB_Y = 138;
   private static final int SCROLL_X = 154;
   private static final int SCROLL_RANGE = 109;
   private static final int THUMB_HEIGHT = 15;
   private static final String[] LABELS = new String[]{
      "Minecraft Full Blocks", "Minecraft Other Blocks", "Minecraft Tools", "Minecraft Weapons", "Minecraft Resources", "Minecraft Food", "Minecraft Items"
   };
   private static final int[][] ITEMS = new int[][]{
      {
            1,
            2,
            3,
            4,
            5,
            7,
            12,
            13,
            14,
            15,
            16,
            17,
            18,
            19,
            20,
            21,
            22,
            23,
            24,
            25,
            35,
            41,
            42,
            45,
            46,
            47,
            48,
            49,
            52,
            54,
            56,
            57,
            58,
            61,
            73,
            79,
            80,
            82,
            84,
            87,
            88,
            89,
            86,
            91,
            95
      },
      {6, 32, 31, 37, 38, 39, 40, 81, 30, 50, 76, 69, 65, 66, 27, 28, 44, 53, 67, 85, 78, 33, 29, 72, 70, 77, 321, 323, 324, 96, 330, 355, 356},
      {256, 257, 258, 259, 269, 270, 271, 273, 274, 275, 277, 278, 279, 284, 285, 286, 290, 291, 292, 293, 294, 346, 347, 345, 359},
      {261, 262, 267, 268, 272, 276, 283, 298, 299, 300, 301, 302, 303, 304, 305, 306, 307, 308, 309, 310, 311, 312, 313, 314, 315, 316, 317},
      {263, 264, 265, 266, 280, 287, 288, 289, 318, 331, 336, 337, 339, 341, 348, 352},
      {260, 281, 282, 295, 296, 297, 319, 320, 322, 344, 349, 350, 353, 357, 335, 354},
      {325, 326, 327, 328, 342, 343, 329, 332, 333, 334, 338, 340, 345, 351, 358, 2256, 2257}
   };
   private final RenderItem renderer = new RenderItem();
   private final ItemStack[] icons = new ItemStack[]{
      new ItemStack(Block.stone),
      new ItemStack(Block.ladder),
      new ItemStack(Item.pickaxeSteel),
      new ItemStack(Item.swordSteel),
      new ItemStack(Item.ingotIron),
      new ItemStack(Item.appleRed),
      new ItemStack(Item.slimeBall)
   };
   private final ItemStack creativeIcon = new ItemStack(Item.diamond);
   private final ItemStack inventoryIcon = new ItemStack(Block.workbench);
   private List<ItemStack> catalogue = catalogueForTab(0);
   private boolean personal;
   private int tab;
   private int row;
   private boolean scrolling;
   private int scrollGrab;
   private ItemStack legacyCursor;

   public GuiRewindCreative(EntityPlayer entityPlayer1) {
      super(entityPlayer1);
      this.field_948_f = false;
   }

   static List<ItemStack> catalogueForTab(int i0) {
      ArrayList var1 = new ArrayList();

      for (int var5 : ITEMS[i0]) {
         appendVariants(var1, var5);
      }

      for (int var6 = 1; var6 < Item.itemsList.length; var6++) {
         if (RewindCreativeItems.variantCount(var6) > 0 && !hasVanillaTab(var6) && extraTab(var6) == i0) {
            appendVariants(var1, var6);
         }
      }

      return var1;
   }

   private static void appendVariants(List<ItemStack> list0, int i1) {
      for (int var2 = 0; var2 < RewindCreativeItems.variantCount(i1); var2++) {
         list0.add(RewindCreativeItems.create(i1, var2, true));
      }
   }

   private static boolean hasVanillaTab(int i0) {
      for (int[] var4 : ITEMS) {
         for (int var8 : var4) {
            if (var8 == i0) {
               return true;
            }
         }
      }

      return false;
   }

   private static int extraTab(int i0) {
      if (i0 < Block.blocksList.length && Block.blocksList[i0] != null) {
         return Block.blocksList[i0].renderAsNormalBlock() ? 0 : 1;
      } else {
         Item var1 = Item.itemsList[i0];
         if (!(var1 instanceof ItemTool) && !(var1 instanceof ItemHoe)) {
            return var1 instanceof ItemFood ? 5 : 6;
         } else {
            return 2;
         }
      }
   }

   private int left() {
      return (this.width - 176) / 2;
   }

   private int top() {
      return (this.height - 166) / 2;
   }

   private int lastRow() {
      return Math.max(0, (this.catalogue.size() + 8 - 1) / 8 - 7);
   }

   private int sliderOffset() {
      return this.lastRow() == 0 ? 0 : this.row * 109 / this.lastRow();
   }

   @Override
   public void handleMouseInput() {
      super.handleMouseInput();
      if (!this.personal) {
         this.row = Math.max(0, Math.min(this.lastRow(), this.row - Integer.signum(Mouse.getEventDWheel())));
      }
   }

   @Override
   protected void mouseClicked(int var1, int var2, int var3) {
      int var4 = var1 - this.left();
      int var5 = var2 - this.top();
      if (inside(var4, var5, 173, 114, 25, 24)) {
         this.rewindCancelInventoryGesture();
         this.personal = false;
         this.playClick();
      } else if (inside(var4, var5, 173, 138, 25, 24)) {
         this.rewindCancelInventoryGesture();
         this.personal = true;
         this.playClick();
      } else if (this.personal) {
         super.mouseClicked(var1, var2, var3);
      } else {
         if (inside(var4, var5, 4, -21, LABELS.length * 24, 24)) {
            this.tab = (var4 - 4) / 24;
            this.catalogue = catalogueForTab(this.tab);
            this.row = 0;
            this.playClick();
         } else if (var3 == 0 && this.lastRow() > 0 && inside(var4, var5, 154, 14 + this.sliderOffset(), 14, 15)) {
            this.scrollGrab = var5 - 14 - this.sliderOffset();
            this.scrolling = true;
         } else if (inside(var4, var5, 8, 14, 144, 126)) {
            this.clickCatalogue(this.itemAt(var4, var5), var3);
         } else if (inside(var4, var5, 8, 142, 162, 18)) {
            int hotbar = (var4 - 8) / 18;
            if (!this.rewindHandleInventoryClick(36 + hotbar, var3)) {
               this.clickHotbar(hotbar, var3);
            }
         }
      }
   }

   @Override
   protected void mouseMovedOrUp(int var1, int var2, int var3) {
      super.mouseMovedOrUp(var1, var2, var3);
      if (this.scrolling) {
         float var4 = (var2 - this.top() - 14 - this.scrollGrab) / 109.0F;
         this.row = Math.min(this.lastRow(), (int)(Math.max(0.0F, var4) * this.lastRow()));
         if (var3 != -1) {
            this.scrolling = false;
         }
      }
   }

   @Override
   protected int rewindMouseSlot(int x, int y) {
      if (this.personal) return super.rewindMouseSlot(x, y);
      int localX = x - this.left();
      int localY = y - this.top();
      return inside(localX, localY, GRID_X, HOTBAR_Y, 9 * CELL, CELL) ? 36 + (localX - GRID_X) / CELL : -1;
   }

   private ItemStack cursor() {
      return this.mc.rewindModes.supportsCreativeCursor() ? this.mc.thePlayer.inventory.getItemStack() : this.legacyCursor;
   }

   private void setCursor(ItemStack itemStack1) {
      if (this.mc.rewindModes.supportsCreativeCursor()) {
         this.mc.rewindModes.setCreativeCursor(itemStack1);
      } else {
         this.legacyCursor = itemStack1;
      }
   }

   private void clickCatalogue(ItemStack itemStack1, int i2) {
      ItemStack var3 = this.cursor();
      boolean var4 = var3 != null && itemStack1 != null && var3.isItemEqual(itemStack1);
      if (itemStack1 != null && i2 == 2) {
         ItemStack var7 = itemStack1.copy();
         var7.stackSize = var7.getMaxStackSize();
         this.setCursor(var7);
      } else if (i2 != 0 || itemStack1 == null || var3 != null && !var4) {
         if (i2 == 1 && var3 != null && var3.stackSize > 1) {
            ItemStack var6 = var3.copy();
            var6.stackSize--;
            this.setCursor(var6);
         } else {
            this.setCursor(null);
         }
      } else {
         ItemStack var5 = var4 ? var3.copy() : itemStack1.copy();
         if (var4) {
            var5.stackSize = Math.min(var5.stackSize + 1, var5.getMaxStackSize());
         }

         this.setCursor(var5);
      }
   }

   private void clickHotbar(int i1, int i2) {
      if (i2 == 0 || i2 == 1) {
         if (!Keyboard.isCreated() || !Keyboard.isKeyDown(42) && !Keyboard.isKeyDown(54)) {
            if (!this.mc.rewindModes.supportsCreativeCursor() && this.legacyCursor != null) {
               ItemStack var3 = this.mc.thePlayer.inventory.getStackInSlot(i1);
               int var4 = var3 != null && var3.isItemEqual(this.legacyCursor) ? var3.stackSize : 0;
               int var5 = Math.min(i2 == 1 ? 1 : this.legacyCursor.stackSize, this.legacyCursor.getMaxStackSize() - var4);
               if (var5 > 0 && this.mc.rewindModes.setCreativeSlot(i1, this.legacyCursor, var4 + var5)) {
                  this.legacyCursor.stackSize -= var5;
                  if (this.legacyCursor.stackSize == 0) {
                     this.legacyCursor = null;
                  }
               }
            } else {
               this.mc.playerController.func_27174_a(this.inventorySlots.windowId, 36 + i1, i2, false, this.mc.thePlayer);
            }
         } else {
            this.mc.rewindModes.setCreativeSlot(i1, null, 0);
         }
      }
   }

   private ItemStack itemAt(int i1, int i2) {
      int var3 = (this.row + (i2 - 14) / 18) * 8 + (i1 - 8) / 18;
      return var3 < this.catalogue.size() ? this.catalogue.get(var3) : null;
   }

   @Override
   public void drawScreen(int var1, int var2, float var3) {
      this.rewindTrackMouse(var1, var2);
      int var4 = this.left();
      int var5 = this.top();
      int var6 = var1 - var4;
      int var7 = var2 - var5;
      if (this.personal) {
         super.drawScreen(var1, var2, var3);
         this.drawSideTabs(var4, var5);
         this.sideTooltip(var6, var7, var1, var2);
      } else {
         this.drawDefaultBackground();
         this.bindBackground();

         for (int var8 = 0; var8 < LABELS.length; var8++) {
            if (var8 != this.tab) {
               this.drawTexturedModalRect(var4 + 4 + var8 * 24, var5 + -21, 176, 0, 24, 24);
            }
         }

         this.drawTexturedModalRect(var4 + 173, var5 + 138, 176, 32, 25, 24);
         this.drawTexturedModalRect(var4, var5, 0, 0, 176, 166);
         this.drawTexturedModalRect(var4 + 173, var5 + 114, 176, 32, 25, 24);
         this.drawTexturedModalRect(var4 + 150, var5 + 4, 208, 0, 9, 8);
         this.drawTexturedModalRect(var4 + 160, var5 + 4, 208, 8, 9, 8);
         this.drawTexturedModalRect(var4 + 154, var5 + 14 + this.sliderOffset(), 240, 1, 14, 15);
         this.drawTexturedModalRect(var4 + 4 + this.tab * 24, var5 + -21, 176, 0, 24, 24);
         this.drawRect(var4 + 150, var5 + 4, var4 + 169, var5 + 12, -2134456634);
         this.beginItems();

         for (int var10 = 0; var10 < LABELS.length; var10++) {
            this.drawItem(this.icons[var10], var4 + 8 + var10 * 24, var5 - 17);
         }

         for (int var11 = 0; var11 < 56 && this.row * 8 + var11 < this.catalogue.size(); var11++) {
            this.drawItem(this.catalogue.get(this.row * 8 + var11), var4 + 8 + var11 % 8 * 18, var5 + 14 + var11 / 8 * 18);
         }

         for (int var12 = 0; var12 < 9; var12++) {
            this.drawItem(this.mc.thePlayer.inventory.getStackInSlot(var12), var4 + 8 + var12 * 18, var5 + 142);
         }

         this.drawSideIcons(var4, var5);
         this.endItems();
         for (int hotbar = 0; hotbar < 9; ++hotbar) {
            if (this.rewindDragSelects(36 + hotbar)) this.highlight(var4 + GRID_X + hotbar * CELL, var5 + HOTBAR_Y);
         }
         this.fontRenderer.drawString(LABELS[this.tab], var4 + 8, var5 + 5, 3618615);
         String var13 = null;
         if (inside(var6, var7, 8, 14, 144, 126)) {
            ItemStack var9 = this.itemAt(var6, var7);
            var13 = itemName(var9);
            this.highlight(var4 + 8 + (var6 - 8) / 18 * 18, var5 + 14 + (var7 - 14) / 18 * 18);
         } else if (inside(var6, var7, 8, 142, 162, 18)) {
            int var14 = (var6 - 8) / 18;
            var13 = itemName(this.mc.thePlayer.inventory.getStackInSlot(var14));
            this.highlight(var4 + 8 + var14 * 18, var5 + 142);
         } else if (inside(var6, var7, 4, -21, LABELS.length * 24, 24)) {
            var13 = LABELS[(var6 - 4) / 24];
         }

         if (this.cursor() != null) {
            GL11.glDisable(2929);
            this.beginItems();
            this.drawItem(this.cursor(), var1 - 8, var2 - 8);
            this.endItems();
            GL11.glEnable(2929);
         } else {
            this.drawTip(var13, var1, var2);
            this.sideTooltip(var6, var7, var1, var2);
         }
      }
   }

   private void drawSideTabs(int i1, int i2) {
      GL11.glDisable(2896);
      this.bindBackground();
      this.drawTexturedModalRect(i1 + 173, i2 + 114, 176, 32, 25, 24);
      this.drawTexturedModalRect(i1 + 173, i2 + 138, 176, 32, 25, 24);
      this.beginItems();
      this.drawSideIcons(i1, i2);
      this.endItems();
   }

   private void drawSideIcons(int i1, int i2) {
      this.drawItem(this.creativeIcon, i1 + 173 + 4, i2 + 114 + 4);
      this.drawItem(this.inventoryIcon, i1 + 173 + 4, i2 + 138 + 4);
   }

   private void sideTooltip(int i1, int i2, int i3, int i4) {
      if (inside(i1, i2, 173, 114, 25, 24)) {
         this.drawTip("Creative", i3, i4);
      } else if (inside(i1, i2, 173, 138, 25, 24)) {
         this.drawTip("Inventory", i3, i4);
      }
   }

   private void bindBackground() {
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
      this.mc.renderEngine.bindTexture(this.mc.renderEngine.getTexture("/rewind/bhcreative_inventory.png"));
   }

   private void beginItems() {
      GL11.glPushMatrix();
      GL11.glRotatef(120.0F, 1.0F, 0.0F, 0.0F);
      RenderHelper.enableStandardItemLighting();
      GL11.glPopMatrix();
      GL11.glEnable(32826);
   }

   private void endItems() {
      GL11.glDisable(32826);
      RenderHelper.disableStandardItemLighting();
      GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private void drawItem(ItemStack itemStack1, int i2, int i3) {
      if (itemStack1 != null) {
         this.renderer.renderItemIntoGUI(this.fontRenderer, this.mc.renderEngine, itemStack1, i2, i3);
         this.renderer.renderItemOverlayIntoGUI(this.fontRenderer, this.mc.renderEngine, itemStack1, i2, i3);
      }
   }

   private void highlight(int i1, int i2) {
      GL11.glDisable(2929);
      this.drawGradientRect(i1, i2, i1 + 16, i2 + 16, -2130706433, -2130706433);
      GL11.glEnable(2929);
   }

   private void drawTip(String string1, int i2, int i3) {
      if (string1 != null && !string1.isEmpty()) {
         int var4 = this.fontRenderer.getStringWidth(string1);
         int var5 = Math.max(3, Math.min(i2 + 12, this.width - var4 - 3));
         int var6 = Math.max(3, i3 - 12);
         GL11.glDisable(2929);
         this.drawGradientRect(var5 - 3, var6 - 3, var5 + var4 + 3, var6 + 11, -1073741824, -1073741824);
         this.fontRenderer.drawStringWithShadow(string1, var5, var6, 16777215);
         GL11.glEnable(2929);
      }
   }

   private static String itemName(ItemStack itemStack0) {
      return itemStack0 == null ? null : StringTranslate.getInstance().translateNamedKey(itemStack0.getItemName());
   }

   private static boolean inside(int i0, int i1, int i2, int i3, int i4, int i5) {
      return i0 >= i2 && i0 < i2 + i4 && i1 >= i3 && i1 < i3 + i5;
   }

   private void playClick() {
      this.mc.sndManager.playSoundFX("random.click", 1.0F, 1.0F);
   }
}
