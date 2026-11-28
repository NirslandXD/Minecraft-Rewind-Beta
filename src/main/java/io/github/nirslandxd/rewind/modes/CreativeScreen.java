package io.github.nirslandxd.rewind.modes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.CharacterUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public final class CreativeScreen extends Screen {
    private static final String[] TABS = {"All", "Blocks", "Tools", "Items"};
    private static final int COLUMNS = 9;
    private static final int ROWS = 4;
    private final ItemRenderer renderer = new ItemRenderer();
    private final List<ItemStack> catalog = Catalog.entries();
    private final List<ItemStack> filtered = new ArrayList<>();
    private String search = "";
    private int tab;
    private int row;

    @Override
    public void init() {
        Keyboard.enableRepeatEvents(true);
        filter();
    }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    protected void keyPressed(char character, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            super.keyPressed(character, key);
        } else if (key == Keyboard.KEY_BACK) {
            if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
            filter();
        } else if (key == Keyboard.KEY_TAB) {
            tab = (tab + 1) % TABS.length;
            filter();
        } else if (search.length() < 48 && CharacterUtils.VALID_CHARACTERS.indexOf(character) >= 0) {
            search += character;
            filter();
        }
    }

    private void filter() {
        filtered.clear();
        String needle = search.toLowerCase(Locale.ROOT);
        for (ItemStack stack : catalog) {
            int category = stack.itemId < 256 ? 1 : stack.isDamageable() ? 2 : 3;
            if ((tab == 0 || tab == category) && (Catalog.name(stack).toLowerCase(Locale.ROOT).contains(needle)
                || String.valueOf(stack.itemId).equals(needle))) filtered.add(stack);
        }
        row = 0;
    }

    private int left() { return (width - 184) / 2; }
    private int top() { return (height - 150) / 2; }

    @Override
    public void onMouseEvent() {
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int max = Math.max(0, (filtered.size() + COLUMNS - 1) / COLUMNS - ROWS);
            row = Math.max(0, Math.min(max, row - Integer.signum(wheel)));
        }
        super.onMouseEvent();
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        int dx = x - left() - 2;
        int dy = y - top();
        if (button == 0 && dy >= 3 && dy < 20 && dx >= 0 && dx < 180) {
            tab = dx / 45;
            filter();
            return;
        }
        ItemStack entry = at(x, y);
        if (entry == null || button > 1 || button < 0) return;
        ItemStack stack = new ItemStack(entry.itemId, button == 0 ? entry.getMaxCount() : 1, entry.getDamage());
        minecraft.player.inventory.setStack(minecraft.player.inventory.selectedSlot, stack);
    }

    private ItemStack at(int x, int y) {
        int dx = x - left() - 2;
        int dy = y - top() - 43;
        if (dx < 0 || dx >= 180 || dy < 0 || dy >= ROWS * 20) return null;
        int index = (row + dy / 20) * COLUMNS + dx / 20;
        return index < filtered.size() ? filtered.get(index) : null;
    }

    @Override
    public void render(int x, int y, float delta) {
        renderBackground();
        int left = left();
        int top = top();
        fill(left, top, left + 184, top + 150, 0xff303030);
        for (int index = 0; index < TABS.length; index++) {
            int x0 = left + 2 + index * 45;
            fill(x0, top + 3, x0 + 43, top + 20, index == tab ? 0xff666666 : 0xff484848);
            drawCenteredTextWithShadow(textRenderer, TABS[index], x0 + 21, top + 8, 0xffffff);
        }
        fill(left + 3, top + 25, left + 181, top + 39, 0xff151515);
        String visible = search;
        while (textRenderer.getWidth(visible) > 160) visible = visible.substring(1);
        drawStringWithShadow(textRenderer, search.isEmpty() ? "Search items" : visible + "_", left + 7, top + 28, 0xffffff);
        for (int slot = 0; slot < ROWS * COLUMNS; slot++) {
            int sx = left + 2 + slot % COLUMNS * 20;
            int sy = top + 43 + slot / COLUMNS * 20;
            boolean hovered = x >= sx && x < sx + 20 && y >= sy && y < sy + 20;
            fill(sx, sy, sx + 19, sy + 19, hovered ? 0xff777777 : 0xff505050);
            int index = row * COLUMNS + slot;
            if (index < filtered.size()) {
                renderer.method_1487(textRenderer, minecraft.textureManager, filtered.get(index), sx + 2, sy + 2);
            }
        }
        ItemStack hovered = at(x, y);
        drawStringWithShadow(textRenderer, hovered == null ? "Choose an item for the active hotbar slot" : Catalog.name(hovered),
            left + 4, top + 130, 0xffffff);
    }
}
