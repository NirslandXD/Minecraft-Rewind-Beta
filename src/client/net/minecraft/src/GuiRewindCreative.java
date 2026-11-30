package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public final class GuiRewindCreative extends GuiScreen {
    private static final int COLUMNS = 9;
    private static final int ROWS = 5;
    private static final int CELL = 20;
    private static final int PAGE_SIZE = COLUMNS * ROWS;
    private final List<ItemStack> matches = new ArrayList<ItemStack>();
    private final RenderItem renderer = new RenderItem();
    private GuiTextField search;
    private int left;
    private int top;
    private int page;

    @Override
    public void initGui() {
        String query = this.search == null ? "" : this.search.getText();
        this.left = this.width / 2 - 100;
        this.top = this.height / 2 - 94;
        this.search = new GuiTextField(this, this.fontRenderer, this.left + 51, this.top + 23, 139, 15, query);
        this.search.setMaxStringLength(32);
        this.search.setFocused(true);
        Keyboard.enableRepeatEvents(true);
        this.filter();
    }

    static List<ItemStack> searchItems(String query) {
        String[] words = query.trim().toLowerCase(Locale.ROOT).split("\\s+");
        List<ItemStack> result = new ArrayList<ItemStack>();
        for (int id = 1; id < Item.itemsList.length; ++id) {
            for (int variant = 0; variant < RewindCreativeItems.variantCount(id); ++variant) {
                ItemStack stack = RewindCreativeItems.create(id, variant, true);
                String text = (itemName(stack) + " " + stack.getItemName() + " " + id).toLowerCase(Locale.ROOT);
                boolean matchesAll = true;
                for (String word : words) {
                    if (!text.contains(word)) {
                        matchesAll = false;
                        break;
                    }
                }
                if (matchesAll) {
                    result.add(stack);
                }
            }
        }
        return result;
    }

    private static String itemName(ItemStack stack) {
        String name = StringTranslate.getInstance().translateNamedKey(stack.getItemName()).trim();
        return name.isEmpty() ? stack.getItemName() : name;
    }

    private void filter() {
        this.matches.clear();
        this.matches.addAll(searchItems(this.search.getText()));
        this.page = 0;
    }

    private int pageCount() {
        return Math.max(1, (this.matches.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private void changePage(int step) {
        this.page = Math.max(0, Math.min(this.pageCount() - 1, this.page + step));
    }

    @Override
    public void updateScreen() {
        this.search.updateCursorCounter();
        if (this.mc.thePlayer.rewindMode() != RewindGameMode.CREATIVE) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
        } else if (key == Keyboard.KEY_PRIOR || key == Keyboard.KEY_NEXT) {
            this.changePage(key == Keyboard.KEY_PRIOR ? -1 : 1);
        } else {
            String before = this.search.getText();
            this.search.textboxKeyTyped(character, key);
            if (!before.equals(this.search.getText())) {
                this.filter();
            }
        }
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        this.changePage(-Integer.signum(Mouse.getEventDWheel()));
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        if (button != 0 && button != 1) {
            return;
        }
        int gridX = x - (this.left + 10);
        int gridY = y - (this.top + 44);
        if (gridX >= 0 && gridX < COLUMNS * CELL && gridY >= 0 && gridY < ROWS * CELL) {
            int index = this.page * PAGE_SIZE + gridY / CELL * COLUMNS + gridX / CELL;
            if (index < this.matches.size()) {
                this.mc.rewindModes.giveCreativeItem(this.matches.get(index), button == 1);
            }
        } else if (button == 0 && gridX >= 0 && gridX < COLUMNS * CELL && y >= this.top + 162 && y < this.top + 182) {
            this.mc.thePlayer.inventory.currentItem = gridX / CELL;
        } else if (button == 0 && y >= this.top + 145 && y < this.top + 159
                && x >= this.left + 142 && x < this.left + 190) {
            this.changePage(x < this.left + 166 ? -1 : 1);
        }
        this.search.setFocused(true);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTick) {
        this.drawDefaultBackground();
        this.drawRect(this.left, this.top, this.left + 200, this.top + 188, 0xff202630);
        this.drawRect(this.left, this.top, this.left + 200, this.top + 1, 0xff7a8eb1);
        this.drawString(this.fontRenderer, "Creative Inventory", this.left + 10, this.top + 9, 0xffffff);
        this.drawString(this.fontRenderer, "Search", this.left + 10, this.top + 27, 0xbfcce0);
        this.search.drawTextBox();
        ItemStack hovered = null;
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.enableStandardItemLighting();
        for (int i = 0; i < PAGE_SIZE; ++i) {
            int x = this.left + 10 + i % COLUMNS * CELL;
            int y = this.top + 44 + i / COLUMNS * CELL;
            int index = this.page * PAGE_SIZE + i;
            boolean over = mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL;
            ItemStack stack = index < this.matches.size() ? this.matches.get(index) : null;
            this.drawSlot(x, y, stack, over);
            if (over) {
                hovered = stack;
            }
        }
        EntityPlayer player = this.mc.thePlayer;
        for (int slot = 0; slot < COLUMNS; ++slot) {
            this.drawSlot(this.left + 10 + slot * CELL, this.top + 162,
                    player.inventory.getStackInSlot(slot), slot == player.inventory.currentItem);
        }
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        String label = hovered != null ? itemName(hovered) : this.matches.isEmpty() ? "No matches" : "Click stack / Right-click one";
        this.drawString(this.fontRenderer, label, this.left + 10, this.top + 149, 0xffffff);
        this.drawCenteredString(this.fontRenderer, "< " + (this.page + 1) + "/" + this.pageCount() + " >", this.left + 169, this.top + 149, 0xbfcce0);
    }

    private void drawSlot(int x, int y, ItemStack stack, boolean selected) {
        GL11.glDisable(GL11.GL_LIGHTING);
        this.drawRect(x, y, x + 19, y + 19, selected ? 0xff476c9a : 0xff313a49);
        GL11.glEnable(GL11.GL_LIGHTING);
        this.renderer.renderItemIntoGUI(this.fontRenderer, this.mc.renderEngine, stack, x + 1, y + 1);
        this.renderer.renderItemOverlayIntoGUI(this.fontRenderer, this.mc.renderEngine, stack, x + 1, y + 1);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
