package io.github.nirslandxd.rewind.modes;

import io.github.nirslandxd.rewind.mixin.ChatHudAccess;
import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.util.CharacterUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

public final class RewindChatScreen extends ChatScreen {
    private static final Map<Minecraft, List<String>> HISTORY = new WeakHashMap<>();
    private static final int PAGE_SIZE = 5;
    private List<String> history;
    private List<String> suggestions = Collections.emptyList();
    private String draft = "";
    private int historyIndex;
    private int cursor;
    private int anchor;
    private int scroll;
    private int selected;
    private int ticks;
    private int viewStart;

    @Override
    public void init() {
        super.init();
        history = HISTORY.computeIfAbsent(minecraft, client -> new ArrayList<>());
        historyIndex = history.size();
        refreshSuggestions();
    }

    @Override
    public void tick() { ticks++; }

    @Override
    protected void keyPressed(char character, int key) {
        boolean control = Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)
            || Keyboard.isKeyDown(Keyboard.KEY_LMETA) || Keyboard.isKeyDown(Keyboard.KEY_RMETA);
        boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        switch (key) {
            case Keyboard.KEY_ESCAPE: minecraft.setScreen(null); return;
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_NUMPADENTER: submit(); return;
            case Keyboard.KEY_TAB: complete(); return;
            case Keyboard.KEY_HOME: moveCursor(0, shift); return;
            case Keyboard.KEY_END: moveCursor(text.length(), shift); return;
            case Keyboard.KEY_LEFT:
            case Keyboard.KEY_RIGHT:
                int direction = key == Keyboard.KEY_LEFT ? -1 : 1;
                int next = !shift && cursor != anchor && !control
                    ? (direction < 0 ? Math.min(cursor, anchor) : Math.max(cursor, anchor))
                    : boundary(direction, control);
                moveCursor(next, shift);
                return;
            case Keyboard.KEY_BACK:
            case Keyboard.KEY_DELETE:
                if (cursor == anchor) anchor = boundary(key == Keyboard.KEY_BACK ? -1 : 1, control);
                replace("");
                return;
            case Keyboard.KEY_UP:
            case Keyboard.KEY_DOWN:
                int step = key == Keyboard.KEY_UP ? -1 : 1;
                if (suggestions.size() > 1 && !control) selected = Math.floorMod(selected + step, suggestions.size());
                else browseHistory(step);
                return;
            case Keyboard.KEY_PRIOR: scroll(linesPerPage()); return;
            case Keyboard.KEY_NEXT: scroll(-linesPerPage()); return;
            default:
                if (control) {
                    if (key == Keyboard.KEY_A) { anchor = 0; cursor = text.length(); refreshSuggestions(); }
                    if (key == Keyboard.KEY_C || key == Keyboard.KEY_X) copy(key == Keyboard.KEY_X);
                    if (key == Keyboard.KEY_V) {
                        String content = getClipboard();
                        if (content != null) replace(content.replace('\n', ' ').replace('\r', ' '));
                    }
                } else if (CharacterUtils.VALID_CHARACTERS.indexOf(character) >= 0) {
                    replace(String.valueOf(character));
                }
        }
    }

    private void moveCursor(int position, boolean selecting) {
        cursor = position;
        if (!selecting) anchor = cursor;
        refreshSuggestions();
    }

    private int boundary(int direction, boolean word) {
        int index = cursor;
        if (!word) return Math.max(0, Math.min(text.length(), index + direction));
        if (direction < 0) {
            while (index > 0 && text.charAt(index - 1) == ' ') index--;
            while (index > 0 && text.charAt(index - 1) != ' ') index--;
        } else {
            while (index < text.length() && text.charAt(index) != ' ') index++;
            while (index < text.length() && text.charAt(index) == ' ') index++;
        }
        return index;
    }

    private void replace(String value) {
        int start = Math.min(cursor, anchor);
        int end = Math.max(cursor, anchor);
        int room = (minecraft.world.isRemote ? 100 : 256) - (text.length() - end + start);
        StringBuilder valid = new StringBuilder();
        for (int index = 0; index < value.length() && valid.length() < room; index++) {
            char character = value.charAt(index);
            if (CharacterUtils.VALID_CHARACTERS.indexOf(character) >= 0) valid.append(character);
        }
        text = text.substring(0, start) + valid + text.substring(end);
        moveCursor(start + valid.length(), false);
    }

    private void copy(boolean cut) {
        if (cursor == anchor) return;
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                new StringSelection(text.substring(Math.min(cursor, anchor), Math.max(cursor, anchor))), null);
            if (cut) replace("");
        } catch (IllegalStateException | HeadlessException ignored) {
        }
    }

    private void complete() {
        if (suggestions.isEmpty()) return;
        int start = Math.max(1, text.lastIndexOf(' ', cursor - 1) + 1);
        int end = text.indexOf(' ', cursor);
        anchor = start;
        cursor = end < 0 ? text.length() : end;
        replace(suggestions.get(selected) + (end < 0 ? " " : ""));
    }

    private void refreshSuggestions() {
        suggestions = minecraft.world.isRemote ? Collections.emptyList()
            : LocalCommands.TREE.suggest(text, cursor, new LocalCommands(minecraft));
        selected = 0;
        ticks = 0;
    }

    private void submit() {
        String message = text.trim();
        if (!message.isEmpty()) {
            if (history.isEmpty() || !message.equals(history.get(history.size() - 1))) history.add(message);
            if (history.size() > 100) history.remove(0);
            if (minecraft.world.isRemote) minecraft.player.sendChatMessage(message);
            else if (message.startsWith("/")) {
                String result = LocalCommands.TREE.execute(message, new LocalCommands(minecraft));
                minecraft.inGameHud.addChatMessage(result);
            } else {
                minecraft.inGameHud.addChatMessage("<" + minecraft.player.name + "> " + message);
            }
        }
        minecraft.setScreen(null);
    }

    private void browseHistory(int direction) {
        if (historyIndex == history.size()) draft = text;
        historyIndex = Math.max(0, Math.min(history.size(), historyIndex + direction));
        text = "";
        cursor = anchor = 0;
        replace(historyIndex == history.size() ? draft : history.get(historyIndex));
    }

    @Override
    public void onMouseEvent() {
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) scroll(Integer.signum(wheel) * 3);
        super.onMouseEvent();
    }

    @Override
    protected void mouseClicked(int x, int y, int button) {
        if (button != 0 || y < height - 13 || y > height - 2) return;
        int index = viewStart;
        while (index < text.length() && textRenderer.getWidth(text.substring(viewStart, index + 1)) < x - 4) index++;
        moveCursor(index, Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT));
    }

    private List<ChatHudLine> lines() {
        return ((ChatHudAccess) minecraft.inGameHud).rewind$getMessages();
    }

    private int linesPerPage() { return Math.max(1, (height - 82) / 9); }

    private void scroll(int count) {
        scroll = Math.max(0, Math.min(Math.max(0, lines().size() - linesPerPage()), scroll + count));
    }

    @Override
    public void render(int x, int y, float delta) {
        List<ChatHudLine> messages = lines();
        for (int index = 0; index < linesPerPage() && scroll + index < messages.size(); index++) {
            int lineY = height - 82 - 9 * index;
            fill(2, lineY - 1, Math.min(322, width - 2), lineY + 8, 0x90000000);
            drawStringWithShadow(textRenderer, messages.get(scroll + index).text, 4, lineY, 0xffffff);
        }
        fill(2, height - 14, width - 2, height - 2, 0xb0000000);
        viewStart = Math.min(viewStart, cursor);
        while (textRenderer.getWidth(text.substring(viewStart, cursor)) > width - 12) viewStart++;
        int end = viewStart;
        while (end < text.length() && textRenderer.getWidth(text.substring(viewStart, end + 1)) <= width - 12) end++;
        int selectionStart = Math.max(viewStart, Math.min(cursor, anchor));
        int selectionEnd = Math.min(end, Math.max(cursor, anchor));
        if (selectionStart < selectionEnd) {
            fill(4 + textRenderer.getWidth(text.substring(viewStart, selectionStart)), height - 13,
                4 + textRenderer.getWidth(text.substring(viewStart, selectionEnd)), height - 3, 0xff265294);
        }
        int commandEnd = text.indexOf(' ');
        if (commandEnd < 0) commandEnd = text.length();
        int split = text.startsWith("/") ? Math.max(viewStart, Math.min(end, commandEnd)) : viewStart;
        String command = text.substring(viewStart, split);
        String preview = minecraft.world.isRemote ? "" : LocalCommands.TREE.preview(text, new LocalCommands(minecraft));
        if (!command.isEmpty()) drawStringWithShadow(textRenderer, command, 4, height - 11,
            preview.isEmpty() ? 0xffa0a0 : 0xffff80);
        drawStringWithShadow(textRenderer, text.substring(split, end), 4 + textRenderer.getWidth(command), height - 11,
            text.startsWith("/") ? 0xb9e3ff : 0xffffff);
        if ((ticks / 6) % 2 == 0) {
            int cursorX = 4 + textRenderer.getWidth(text.substring(viewStart, cursor));
            fill(cursorX, height - 12, cursorX + 1, height - 3, 0xffe0e0e0);
        }
        if (!preview.isEmpty()) drawStringWithShadow(textRenderer, preview, 4, height - 24, 0xb0b0b0);
        int from = Math.max(0, selected - PAGE_SIZE + 1);
        for (int index = from; index < Math.min(suggestions.size(), from + PAGE_SIZE); index++) {
            String suggestion = suggestions.get(index);
            int lineY = height - 35 - 9 * (index - from);
            fill(2, lineY - 1, 10 + textRenderer.getWidth(suggestion), lineY + 8, 0xe0202020);
            drawStringWithShadow(textRenderer, suggestion, 4, lineY, index == selected ? 0xffff80 : 0xffffff);
        }
    }
}
