package net.minecraft.src;

final class RewindCreativeItems {
    private RewindCreativeItems() {
    }

    static int variantCount(int id) {
        if (id <= 0 || id >= Item.itemsList.length || Item.itemsList[id] == null) {
            return 0;
        }
        switch (id) {
        case 8: case 9: case 10: case 11: // Fluids are supplied as buckets.
        case 26: case 34: case 36: case 43: case 51: case 55:
        case 59: case 62: case 63: case 64: case 68: case 71:
        case 74: case 75: case 83: case 90: case 92: case 93: case 94:
            // Block states represented by another item or unsafe to place directly.
            return 0;
        case 6:   // Saplings
        case 17:  // Logs
        case 18:  // Leaves
            return 3;
        case 44:  // Slabs
            return 4;
        case 35:  // Wool
        case 351: // Dyes
            return 16;
        case 263: // Coal and charcoal
            return 2;
        default:
            return 1;
        }
    }

    static ItemStack create(int id, int damage, boolean single) {
        if (damage < 0 || damage >= variantCount(id)) {
            return null;
        }
        return new ItemStack(id, single ? 1 : Item.itemsList[id].getItemStackLimit(), damage);
    }

    static boolean give(EntityPlayer player, int id, int damage, int slot, boolean single) {
        if (player.rewindMode() != RewindGameMode.CREATIVE || slot < 0 || slot >= 9) {
            return false;
        }
        ItemStack stack = create(id, damage, single);
        if (stack == null) {
            return false;
        }
        player.inventory.setInventorySlotContents(slot, stack);
        return true;
    }
}
