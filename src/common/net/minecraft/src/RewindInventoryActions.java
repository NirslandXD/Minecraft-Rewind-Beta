package net.minecraft.src;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class RewindInventoryActions {
    // Packet 102 keeps its existing layout. Negotiated actions use its mouse-button byte.
    static final int CLONE = 2;
    static final int COLLECT = 3;
    static final int QUICK_MOVE = 4;
    static final int DROP_ONE = 5;
    static final int DROP_STACK = 6;
    static final int HOTBAR_FIRST = 7;
    static final int HOTBAR_LAST = HOTBAR_FIRST + 8;
    static final int DRAG_LEFT = 16;
    static final int DRAG_RIGHT = 17;
    static final int DRAG_CREATIVE = 18;
    static final int DRAG_ADD = 19;
    static final int DRAG_END = 20;
    static final int OUTSIDE = -999;

    private final Set<Integer> dragSlots = new LinkedHashSet<Integer>();
    private ItemStack dragCursor;
    private EntityPlayer dragPlayer;
    private int dragMode;

    void clearDrag() {
        this.dragSlots.clear();
        this.dragCursor = null;
        this.dragPlayer = null;
    }

    ItemStack click(Container container, List<Slot> slots, int index, int action, EntityPlayer player) {
        if(RewindGameMode.isSpectator(player)) {
            this.clearDrag();
            return null;
        }

        if(action >= DRAG_LEFT && action <= DRAG_END) {
            return this.drag(slots, index, action, player);
        }

        this.clearDrag();
        if(index < 0 || index >= slots.size()) return null;

        Slot slot = slots.get(index);
        ItemStack before = copy(slot.getStack());
        InventoryPlayer inventory = player.inventory;
        switch(action) {
        case CLONE:
            if(player.rewindMode() == RewindGameMode.CREATIVE && inventory.getItemStack() == null && before != null) {
                ItemStack clone = before.copy();
                clone.stackSize = clone.getMaxStackSize();
                inventory.setItemStack(clone);
            }
            break;
        case COLLECT:
            collect(slots, inventory);
            break;
        case QUICK_MOVE:
            quickMove(container, slots, index);
            break;
        case DROP_ONE:
        case DROP_STACK:
            if(inventory.getItemStack() == null && before != null) {
                int count = action == DROP_STACK || slot instanceof SlotCrafting ? before.stackSize : 1;
                player.dropPlayerItem(take(slot, count));
            }
            break;
        default:
            if(action >= HOTBAR_FIRST && action <= HOTBAR_LAST && inventory.getItemStack() == null) {
                swapHotbar(slots, slot, action - HOTBAR_FIRST);
            }
            break;
        }
        return before;
    }

    private ItemStack drag(List<Slot> slots, int index, int action, EntityPlayer player) {
        InventoryPlayer inventory = player.inventory;
        ItemStack cursor = inventory.getItemStack();

        if(action >= DRAG_LEFT && action <= DRAG_CREATIVE) {
            this.clearDrag();
            if(index == OUTSIDE && cursor != null && cursor.stackSize > 0
                    && (action != DRAG_CREATIVE || player.rewindMode() == RewindGameMode.CREATIVE)) {
                this.dragCursor = cursor.copy();
                this.dragPlayer = player;
                this.dragMode = action;
            }
            return null;
        }

        if(this.dragCursor == null || this.dragPlayer != player || !ItemStack.areItemStacksEqual(cursor, this.dragCursor)
                || (this.dragMode == DRAG_CREATIVE && player.rewindMode() != RewindGameMode.CREATIVE)) {
            this.clearDrag();
            return action == DRAG_END ? copy(cursor) : null;
        }

        if(action == DRAG_ADD) {
            if(index >= 0 && index < slots.size() && canDragInto(slots.get(index), cursor)
                    && (this.dragMode == DRAG_CREATIVE || this.dragSlots.size() < cursor.stackSize)) {
                this.dragSlots.add(index);
            }
            return null;
        }

        ItemStack before = cursor.copy();
        if(index == OUTSIDE) {
            List<Slot> eligible = new ArrayList<Slot>();
            for(int selected : this.dragSlots) {
                Slot slot = slots.get(selected);
                if(canDragInto(slot, cursor)) eligible.add(slot);
            }
            if(!eligible.isEmpty()) {
                int share = this.dragMode == DRAG_LEFT ? cursor.stackSize / eligible.size() : 1;
                for(Slot slot : eligible) {
                    int capacity = room(slot, cursor);
                    if(this.dragMode == DRAG_CREATIVE) {
                        insert(slot, cursor, capacity);
                    } else {
                        int count = Math.min(share, capacity);
                        insert(slot, cursor, count);
                        cursor.stackSize -= count;
                    }
                }
                if(cursor.stackSize == 0) inventory.setItemStack(null);
            }
        }
        this.clearDrag();
        return before;
    }

    static boolean canDragInto(Slot slot, ItemStack cursor) {
        return slot != null && cursor != null && room(slot, cursor) > 0;
    }

    private static void collect(List<Slot> slots, InventoryPlayer inventory) {
        ItemStack cursor = inventory.getItemStack();
        if(cursor == null) return;
        int maximum = cursor.getMaxStackSize();

        // Draw from partial stacks first, and leave recipe/smelting outputs alone.
        for(int pass = 0; pass < 2; ++pass) {
            for(Slot slot : slots) {
                if(cursor.stackSize >= maximum) return;
                ItemStack stack = slot.getStack();
                if(matches(cursor, stack) && slot.isItemValid(stack) && (pass == 1 || stack.stackSize < maximum)) {
                    cursor.stackSize += take(slot, Math.min(stack.stackSize, maximum - cursor.stackSize)).stackSize;
                }
            }
        }
    }

    private static void quickMove(Container container, List<Slot> slots, int index) {
        Slot source = slots.get(index);
        ItemStack stack = source.getStack();
        if(stack == null || stack.stackSize <= 0) return;

        int playerStart = slots.size() - 36;
        int hotbarStart = slots.size() - 9;
        if(index < playerStart) {
            if(source instanceof SlotCrafting) {
                ItemStack recipe = stack.copy();
                // Only consume ingredients when an entire recipe result fits.
                while(ItemStack.areItemStacksEqual(recipe, source.getStack())
                        && move(slots, source, playerStart, slots.size(), true, true)) {
                    // Taking the result recomputes the crafting slot.
                }
            } else {
                move(slots, source, playerStart, slots.size(), true, false);
            }
        } else if(container instanceof ContainerChest || container instanceof ContainerDispenser) {
            move(slots, source, 0, playerStart, false, false);
        } else if(container instanceof ContainerFurnace && FurnaceRecipes.smelting().getSmeltingResult(stack.itemID) != null) {
            move(slots, source, 0, 1, false, false);
        } else if(container instanceof ContainerFurnace && TileEntityFurnace.getItemBurnTime(stack) > 0) {
            move(slots, source, 1, 2, false, false);
        } else {
            if(container instanceof ContainerPlayer && stack.getItem() instanceof ItemArmor
                    && move(slots, source, 5, 9, false, false)) return;
            if(index < hotbarStart) {
                move(slots, source, hotbarStart, slots.size(), false, false);
            } else {
                move(slots, source, playerStart, hotbarStart, false, false);
            }
        }
    }

    private static boolean move(List<Slot> slots, Slot source, int first, int end, boolean reverse, boolean whole) {
        ItemStack stack = source.getStack();
        int remaining = stack.stackSize;
        if(whole) {
            int capacity = 0;
            for(int i = first; i < end && capacity < remaining; ++i) {
                capacity += room(slots.get(i), stack);
            }
            if(capacity < remaining) return false;
        }

        for(int pass = 0; pass < 2 && remaining > 0; ++pass) {
            for(int i = 0; i < end - first && remaining > 0; ++i) {
                Slot target = slots.get(reverse ? end - 1 - i : first + i);
                if((target.getStack() == null) != (pass == 1)) continue;
                int count = Math.min(remaining, room(target, stack));
                if(count > 0) {
                    insert(target, stack, count);
                    remaining -= count;
                }
            }
        }

        int moved = stack.stackSize - remaining;
        if(moved == 0) return false;
        take(source, moved);
        return true;
    }

    private static void swapHotbar(List<Slot> slots, Slot source, int index) {
        Slot hotbar = slots.get(slots.size() - 9 + index);
        if(hotbar == source) return;

        ItemStack from = source.getStack();
        ItemStack held = hotbar.getStack();
        if(!fits(hotbar, from)) return;

        if(!(source instanceof SlotCrafting) && fits(source, held)) {
            if(from != null) take(source, from.stackSize);
            source.putStack(held);
            hotbar.putStack(from);
        } else if(from != null && room(hotbar, from) >= from.stackSize) {
            // Output slots may be taken from but never accept the hotbar item.
            ItemStack taken = take(source, from.stackSize);
            insert(hotbar, taken, taken.stackSize);
        }
    }

    private static ItemStack take(Slot slot, int count) {
        ItemStack taken = slot.decrStackSize(count);
        slot.onPickupFromSlot(taken);
        return taken;
    }

    private static void insert(Slot slot, ItemStack stack, int count) {
        ItemStack existing = slot.getStack();
        ItemStack result = existing == null ? stack.copy() : existing.copy();
        result.stackSize = (existing == null ? 0 : existing.stackSize) + count;
        slot.putStack(result);
    }

    private static int room(Slot slot, ItemStack stack) {
        ItemStack current = slot.getStack();
        if(!slot.isItemValid(stack) || current != null && !matches(current, stack)) return 0;
        return Math.max(0, Math.min(slot.getSlotStackLimit(), stack.getMaxStackSize())
                - (current == null ? 0 : current.stackSize));
    }

    private static boolean fits(Slot slot, ItemStack stack) {
        return stack == null || slot.isItemValid(stack)
                && stack.stackSize <= Math.min(slot.getSlotStackLimit(), stack.getMaxStackSize());
    }

    private static boolean matches(ItemStack first, ItemStack second) {
        return second != null && first.isItemEqual(second);
    }

    private static ItemStack copy(ItemStack stack) {
        return stack == null ? null : stack.copy();
    }
}
