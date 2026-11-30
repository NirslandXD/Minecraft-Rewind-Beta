package net.minecraft.src;

public final class ItemRewindRottenFlesh extends ItemFood {
    public ItemRewindRottenFlesh(int id) {
        super(id, 4, false);
        this.setIconCoord(15, 14);
        this.setItemName("rewindRottenFlesh");
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if(stack.stackSize > 0) {
            super.onItemRightClick(stack, world, player);
            player.applyRewindPoison();
        }
        return stack;
    }
}
