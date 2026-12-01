package net.minecraft.src;

/** Resolves a placed block's inventory form while preserving hotbar-only selection. */
public final class RewindPickBlock {
	private RewindPickBlock() {
	}

	public static void select(InventoryPlayer inventory, int blockId, int metadata) {
		ItemStack target = resolve(blockId, metadata);
		if(target == null || selectHotbar(inventory, target)) {
			return;
		}
		if(blockId == Block.grass.blockID) {
			selectHotbar(inventory, new ItemStack(Block.dirt, 1, 0));
		} else if(blockId == Block.bedrock.blockID) {
			selectHotbar(inventory, new ItemStack(Block.stone, 1, 0));
		}
	}

	private static boolean selectHotbar(InventoryPlayer inventory, ItemStack target) {
		boolean hasSubtypes = target.getItem().getHasSubtypes();
		for(int slot = 0; slot < 9; ++slot) {
			ItemStack candidate = inventory.mainInventory[slot];
			if(candidate != null && candidate.itemID == target.itemID
				&& (!hasSubtypes || candidate.getItemDamage() == target.getItemDamage())) {
				inventory.currentItem = slot;
				return true;
			}
		}
		return false;
	}

	static ItemStack resolve(int blockId, int metadata) {
		Block block = blockId > 0 && blockId < Block.blocksList.length ? Block.blocksList[blockId] : null;
		if(block == null || block == Block.fire || block == Block.portal || block == Block.pistonMoving
			|| block == Block.pistonExtension || block.blockMaterial.getIsLiquid()) {
			return null;
		}
		if(block == Block.signPost || block == Block.signWall) {
			return new ItemStack(Item.sign);
		}
		if(block == Block.doorWood || block == Block.doorSteel) {
			return new ItemStack(block == Block.doorWood ? Item.doorWood : Item.doorSteel);
		}
		if(block == Block.redstoneRepeaterActive || block == Block.redstoneRepeaterIdle) {
			return new ItemStack(Item.redstoneRepeater);
		}
		if(block == Block.redstoneWire) {
			return new ItemStack(Item.redstone);
		}
		if(block == Block.blockBed) {
			return new ItemStack(Item.bed);
		}
		if(block == Block.cake) {
			return new ItemStack(Item.cake);
		}
		if(block == Block.reed) {
			return new ItemStack(Item.reed);
		}
		if(block == Block.crops) {
			return new ItemStack(Item.seeds);
		}
		if(block == Block.stoneOvenActive) {
			return new ItemStack(Block.stoneOvenIdle);
		}
		if(block == Block.torchRedstoneIdle) {
			return new ItemStack(Block.torchRedstoneActive);
		}
		if(block == Block.oreRedstoneGlowing) {
			return new ItemStack(Block.oreRedstone);
		}
		if(block == Block.tilledField) {
			return new ItemStack(Block.dirt);
		}
		if(block == Block.stairDouble) {
			block = Block.stairSingle;
		}
		Item item = Item.itemsList[block.blockID];
		if(item == null) {
			return null;
		}
		int damage = item.getHasSubtypes() ? block.damageDropped(metadata) : 0;
		return new ItemStack(item, 1, damage);
	}
}
