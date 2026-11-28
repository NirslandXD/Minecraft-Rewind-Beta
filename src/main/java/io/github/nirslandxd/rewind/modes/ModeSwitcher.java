package io.github.nirslandxd.rewind.modes;

import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;

public final class ModeSwitcher extends Screen {
    private static final GameMode[] MODES = GameMode.values();
    private int selected;
    private boolean openingKey = true;

    public ModeSwitcher(GameMode current) {
        selected = current == GameMode.CREATIVE ? 0 : 1;
    }

    @Override
    public void tick() {
        if (!Keyboard.isKeyDown(Keyboard.KEY_F3)) {
            if (new LocalCommands(minecraft).permissionLevel() >= 2) {
                new LocalCommands(minecraft).setMode(MODES[selected]);
            }
            minecraft.setScreen(null);
        }
    }

    @Override
    protected void keyPressed(char character, int key) {
        if (key == Keyboard.KEY_F4 && !Keyboard.isRepeatEvent()) {
            if (openingKey) openingKey = false;
            else selected = (selected + 1) % MODES.length;
        }
        if (key == Keyboard.KEY_ESCAPE) minecraft.setScreen(null);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        int column = x - ((width - 198) / 2);
        if (button == 0 && column >= 0 && column < 198 && y >= height / 2 && y < height / 2 + 27) {
            selected = column / 66;
        }
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(int x, int y, float delta) {
        int left = (width - 198) / 2;
        int top = height / 2;
        fill(left - 8, top - 26, left + 206, top + 48, 0xe0222222);
        drawCenteredTextWithShadow(textRenderer, "Game mode", width / 2, top - 18, 0xffffff);
        for (int index = 0; index < MODES.length; index++) {
            int start = left + index * 66;
            fill(start, top, start + 64, top + 26, index == selected ? 0xff666666 : 0xff3a3a3a);
            drawCenteredTextWithShadow(textRenderer, MODES[index].label, start + 32, top + 9, 0xffffff);
        }
        drawCenteredTextWithShadow(textRenderer, "F4 to cycle   Release F3 to apply", width / 2, top + 34, 0xc0c0c0);
    }
}
