package net.minecraft.src;

import java.util.LinkedHashSet;
import java.util.Set;

final class RewindInventoryInput {
    private static final long DOUBLE_CLICK_MILLIS = 250L;

    private final GuiContainer screen;
    private final Set<Integer> selected = new LinkedHashSet<Integer>();
    private int button = -1;
    private int pressedSlot;
    private boolean moved;
    private int lastPickupSlot = -1;
    private long lastPickupAt;

    RewindInventoryInput(GuiContainer screen) {
        this.screen = screen;
    }

    void press(int slot, int button, boolean shift, ItemStack cursor, boolean creative, long now) {
        if(this.button != -1) return;
        if(button == 0 && !shift && slot >= 0 && cursor != null && slot == this.lastPickupSlot
                && now - this.lastPickupAt <= DOUBLE_CLICK_MILLIS) {
            this.lastPickupSlot = -1;
            this.screen.rewindSendClick(slot, RewindInventoryActions.COLLECT);
            return;
        }

        this.lastPickupSlot = -1;
        if(button < 0 || button > 2 || button == 2 && !creative) return;
        if(shift && button < 2 && slot >= 0) {
            this.screen.rewindSendClick(slot, RewindInventoryActions.QUICK_MOVE);
        } else if(cursor != null) {
            this.button = button;
            this.pressedSlot = slot;
            this.moved = false;
            this.add(slot, cursor);
        } else if(slot != -1) {
            this.screen.rewindSendClick(slot, button);
            if(button == 0 && slot >= 0 && this.screen.rewindCursor() != null) {
                this.lastPickupSlot = slot;
                this.lastPickupAt = now;
            }
        }
    }

    void moveOrRelease(int slot, int releasedButton, ItemStack cursor) {
        if(this.button < 0 || releasedButton != -1 && releasedButton != this.button) return;
        if(cursor == null) {
            this.cancel();
            return;
        }

        this.moved |= slot != this.pressedSlot;
        this.add(slot, cursor);
        if(releasedButton != this.button) return;

        if(this.moved && !this.selected.isEmpty()) {
            this.screen.rewindSendClick(RewindInventoryActions.OUTSIDE, RewindInventoryActions.DRAG_LEFT + this.button);
            for(int target : this.selected) this.screen.rewindSendClick(target, RewindInventoryActions.DRAG_ADD);
            this.screen.rewindSendClick(RewindInventoryActions.OUTSIDE, RewindInventoryActions.DRAG_END);
        } else if(this.pressedSlot != -1 && this.button != 2 && (!this.moved || slot == this.pressedSlot)) {
            this.screen.rewindSendClick(this.pressedSlot, this.button);
        }
        this.cancel();
    }

    private void add(int slot, ItemStack cursor) {
        if(slot >= 0 && (this.button == 2 || this.selected.size() < cursor.stackSize)
                && RewindInventoryActions.canDragInto(this.screen.inventorySlots.getSlot(slot), cursor)) {
            this.selected.add(slot);
        }
    }

    boolean isSelected(int slot) {
        return this.moved && this.selected.contains(slot);
    }

    void cancel() {
        this.button = -1;
        this.moved = false;
        this.lastPickupSlot = -1;
        this.selected.clear();
    }
}
