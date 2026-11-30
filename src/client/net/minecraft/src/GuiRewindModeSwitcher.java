package net.minecraft.src;

import org.lwjgl.input.Keyboard;

public final class GuiRewindModeSwitcher extends GuiScreen {
    private final RewindGameMode[] modes = RewindGameMode.values();
    private int selected;

    GuiRewindModeSwitcher(RewindGameMode previousMode) {
        this.selected = previousMode.ordinal();
    }

    @Override
    public void updateScreen() {
        if (!Keyboard.isKeyDown(Keyboard.KEY_F3)) {
            this.mc.rewindModes.requestMode(this.modes[this.selected]);
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    protected void keyTyped(char character, int key) {
        if (key == Keyboard.KEY_F4 || key == Keyboard.KEY_RIGHT) {
            this.selected = (this.selected + 1) % this.modes.length;
        } else if (key == Keyboard.KEY_LEFT) {
            this.selected = (this.selected + this.modes.length - 1) % this.modes.length;
        } else if (key == Keyboard.KEY_ESCAPE) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTick) {
        int left = this.width / 2 - 111;
        int top = this.height / 2 - 38;
        this.drawRect(left, top, left + 222, top + 76, 0xf0191d26);
        this.drawRect(left, top, left + 222, top + 1, 0xff7a8eb1);
        this.drawCenteredString(this.fontRenderer, "Game Mode", this.width / 2, top + 10, 0xffffff);
        for (int i = 0; i < this.modes.length; ++i) {
            int x = left + 9 + i * 69;
            this.drawRect(x, top + 29, x + 66, top + 49, i == this.selected ? 0xff476c9a : 0xff2b3443);
            this.drawCenteredString(this.fontRenderer, this.modes[i].label, x + 33, top + 35, 0xffffff);
        }
        this.drawCenteredString(this.fontRenderer, "F4 to cycle   |   Release F3 to apply", this.width / 2, top + 58, 0xbfcce0);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
