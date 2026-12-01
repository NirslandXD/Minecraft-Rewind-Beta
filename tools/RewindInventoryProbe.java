package net.minecraft.src;

import java.lang.reflect.Method;

final class RewindInventoryProbe {
    private static final Method CLICK = findClick();

    static void run(World world, EntityPlayer player) throws Exception {
        checkTransfers(world, player);
        clear(player);
        checkGestures(player);
        clear(player);
        checkCreative(player);
        System.out.println("Rewind inventory actions passed");
    }

    private static void checkTransfers(World world, EntityPlayer player) throws Exception {
        TileEntityChest chest = new TileEntityChest();
        Container chestWindow = new ContainerChest(player.inventory, chest);
        chestWindow.getSlot(0).putStack(new ItemStack(Block.stone, 37));
        click(chestWindow, 0, RewindInventoryActions.QUICK_MOVE, player);
        require(chestWindow.getSlot(0).getStack() == null && size(player.inventory.getStackInSlot(8)) == 37,
                "quick-move transfers an entire chest stack");
        click(chestWindow, chest.getSizeInventory() + 35, RewindInventoryActions.QUICK_MOVE, player);
        require(size(chestWindow.getSlot(0).getStack()) == 37 && player.inventory.getStackInSlot(8) == null,
                "quick-move transfers a whole stack back to the chest");

        Container dispenser = new ContainerDispenser(player.inventory, new TileEntityDispenser());
        dispenser.getSlot(0).putStack(new ItemStack(Item.arrow, 22));
        click(dispenser, 0, RewindInventoryActions.QUICK_MOVE, player);
        require(dispenser.getSlot(0).getStack() == null && size(player.inventory.getStackInSlot(8)) == 22,
                "quick-move transfers an entire dispenser stack");
        clear(player);

        Container furnace = new ContainerFurnace(player.inventory, new TileEntityFurnace());
        player.inventory.setInventorySlotContents(9, new ItemStack(Block.oreIron, 11));
        player.inventory.setInventorySlotContents(10, new ItemStack(Item.coal, 5));
        click(furnace, 3, RewindInventoryActions.QUICK_MOVE, player);
        click(furnace, 4, RewindInventoryActions.QUICK_MOVE, player);
        require(size(furnace.getSlot(0).getStack()) == 11 && size(furnace.getSlot(1).getStack()) == 5,
                "quick-move routes smeltables and fuel to the appropriate inputs");
        furnace.getSlot(2).putStack(new ItemStack(Item.ingotIron, 23));
        click(furnace, 2, RewindInventoryActions.QUICK_MOVE, player);
        require(furnace.getSlot(2).getStack() == null && size(player.inventory.getStackInSlot(8)) == 23,
                "quick-move transfers an entire furnace output");
        clear(player);

        ContainerWorkbench bench = new ContainerWorkbench(player.inventory, world, 8, 115, 8);
        for(int i = 0; i < 36; ++i) player.inventory.setInventorySlotContents(i, new ItemStack(Block.cobblestone, 64));
        player.inventory.setInventorySlotContents(8, new ItemStack(Block.planks, 61));
        bench.getSlot(1).putStack(new ItemStack(Block.wood, 3));
        click(bench, 0, RewindInventoryActions.QUICK_MOVE, player);
        require(size(bench.getSlot(1).getStack()) == 3 && size(player.inventory.getStackInSlot(8)) == 61,
                "crafting never partially transfers a result or consumes its ingredients");
        player.inventory.setInventorySlotContents(8, null);
        click(bench, 0, RewindInventoryActions.QUICK_MOVE, player);
        require(bench.getSlot(1).getStack() == null && size(player.inventory.getStackInSlot(8)) == 12,
                "quick-move repeats all available crafts");
    }

    private static void checkGestures(EntityPlayer player) throws Exception {
        Container window = new ContainerPlayer(player.inventory);
        window.getSlot(9).putStack(new ItemStack(Block.cloth, 48, 14));
        window.getSlot(10).putStack(new ItemStack(Block.cloth, 19, 14));
        window.getSlot(11).putStack(new ItemStack(Block.cloth, 14, 15));
        player.inventory.setItemStack(new ItemStack(Block.cloth, 3, 14));
        click(window, 9, RewindInventoryActions.COLLECT, player);
        require(size(player.inventory.getItemStack()) == 64 && size(window.getSlot(10).getStack()) == 6
                && size(window.getSlot(11).getStack()) == 14, "collect honors stack limit and variants");

        player.inventory.setItemStack(new ItemStack(Block.stone, 8));
        drag(window, player, RewindInventoryActions.DRAG_LEFT, 12, 13, 14, 11);
        require(size(window.getSlot(12).getStack()) == 2 && size(window.getSlot(13).getStack()) == 2
                && size(window.getSlot(14).getStack()) == 2 && size(player.inventory.getItemStack()) == 2,
                "left drag divides among compatible slots and keeps the remainder");
        drag(window, player, RewindInventoryActions.DRAG_RIGHT, 12, 12, 13, 14);
        require(size(window.getSlot(12).getStack()) == 3 && size(window.getSlot(13).getStack()) == 3
                && size(window.getSlot(14).getStack()) == 2 && player.inventory.getItemStack() == null,
                "right drag deposits once per slot and stops when the cursor is empty");

        click(window, 12, RewindInventoryActions.HOTBAR_FIRST + 2, player);
        require(size(player.inventory.getStackInSlot(2)) == 3 && window.getSlot(12).getStack() == null,
                "number-key action moves the hovered stack to the chosen hotbar slot");
        click(window, 38, RewindInventoryActions.DROP_ONE, player);
        require(size(player.inventory.getStackInSlot(2)) == 2, "drop-one keeps the remainder");
        click(window, 38, RewindInventoryActions.DROP_STACK, player);
        require(player.inventory.getStackInSlot(2) == null, "drop-stack removes the whole stack");

        window.getSlot(17).putStack(new ItemStack(Item.helmetSteel));
        click(window, 17, RewindInventoryActions.QUICK_MOVE, player);
        require(window.getSlot(5).getStack().itemID == Item.helmetSteel.shiftedIndex, "quick-move equips empty armor slots");
    }

    private static void checkCreative(EntityPlayer player) throws Exception {
        Container window = new ContainerPlayer(player.inventory);
        window.getSlot(9).putStack(new ItemStack(Block.planks, 4));
        click(window, 9, RewindInventoryActions.CLONE, player);
        require(player.inventory.getItemStack() == null, "Survival cannot clone stacks");
        player.inventory.setItemStack(new ItemStack(Block.planks, 1));
        drag(window, player, RewindInventoryActions.DRAG_CREATIVE, 10, 11);
        require(window.getSlot(10).getStack() == null && window.getSlot(11).getStack() == null,
                "Survival cannot distribute unlimited stacks");
        player.inventory.setItemStack(null);

        player.rewindSetMode(RewindGameMode.CREATIVE);
        click(window, 9, RewindInventoryActions.CLONE, player);
        require(size(window.getSlot(9).getStack()) == 4 && size(player.inventory.getItemStack()) == 64,
                "Creative clones a full stack and preserves the source");
        drag(window, player, RewindInventoryActions.DRAG_CREATIVE, 9, 10, 11);
        require(size(window.getSlot(9).getStack()) == 64 && size(window.getSlot(10).getStack()) == 64
                && size(window.getSlot(11).getStack()) == 64 && size(player.inventory.getItemStack()) == 64,
                "Creative middle drag fills each eligible slot and preserves the cursor");
    }

    private static void drag(Container window, EntityPlayer player, int action, int... slots) throws Exception {
        click(window, RewindInventoryActions.OUTSIDE, action, player);
        for(int slot : slots) click(window, slot, RewindInventoryActions.DRAG_ADD, player);
        click(window, RewindInventoryActions.OUTSIDE, RewindInventoryActions.DRAG_END, player);
    }

    private static void clear(EntityPlayer player) {
        for(int i = 0; i < player.inventory.getSizeInventory(); ++i) player.inventory.setInventorySlotContents(i, null);
        player.inventory.setItemStack(null);
    }

    private static Method findClick() {
        for(String name : new String[]{"func_27280_a", "func_27085_a"}) {
            try {
                return Container.class.getMethod(name, int.class, int.class, boolean.class, EntityPlayer.class);
            } catch(NoSuchMethodException ignored) {
                // Client and server have different mapped names.
            }
        }
        throw new AssertionError("Container click method unavailable");
    }

    private static void click(Container window, int slot, int action, EntityPlayer player) throws Exception {
        CLICK.invoke(window, slot, action, false, player);
    }

    private static int size(ItemStack stack) {
        return stack == null ? 0 : stack.stackSize;
    }

    private static void require(boolean passed, String message) {
        if(!passed) throw new AssertionError(message);
    }
}
