package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import javax.imageio.ImageIO;

public final class RewindClientUiProbe {
	public static void main(String[] args) throws Exception {
		checkSettings(new File(args[0]));
		checkVideoSlider();
		require(!new KeyBinding("unbound", 0).matches(0) && new KeyBinding("jump", 57).matches(57),
			"unbound keys ignore character-only events and assigned keys still match");
		checkPickBlock();
		checkCreativeCatalogue();
		checkArmorIcons();
		checkPoisonHearts();
		System.out.println("Rewind client UI probe passed");
	}

	private static void checkCreativeCatalogue() {
		require(GuiRewindCreative.catalogueForTab(0).stream().anyMatch(
			stack -> stack.itemID == Block.cloth.blockID && stack.getItemDamage() == 9),
			"full blocks includes colored wool variants");
		require(GuiRewindCreative.catalogueForTab(2).stream().anyMatch(
			stack -> stack.itemID == Item.rewindLapisPickaxe.shiftedIndex),
			"tools includes Rewind pickaxes");
	}

	private static void checkSettings(File directory) {
		GameSettings defaults = new GameSettings(null, directory);
		require(defaults.rewindWindowsMmcss && defaults.rewindDepthPrecision && defaults.rewindTcpNoDelay,
			"Windows scheduling, preferred depth, and TCP no-delay are on by default");
		require(!defaults.rewindRawMouseInput && defaults.rewindAutosaveSeconds == 30,
			"raw mouse is opt-in and autosave defaults to thirty seconds");
		defaults.rewindWindowsMmcss = false;
		defaults.rewindDepthPrecision = false;
		defaults.rewindTcpNoDelay = false;
		defaults.rewindRawMouseInput = true;
		defaults.rewindAutosaveSeconds = 60;
		defaults.lastServer = "example.invalid:25565";
		defaults.saveOptions();
		GameSettings reloaded = new GameSettings(null, directory);
		require(!reloaded.rewindWindowsMmcss && !reloaded.rewindDepthPrecision && !reloaded.rewindTcpNoDelay,
			"boolean opt-outs persist");
		require(reloaded.rewindRawMouseInput && reloaded.rewindAutosaveSeconds == 60,
			"raw mouse and autosave overrides persist");
		require(defaults.lastServer.equals(reloaded.lastServer), "options loader preserves the server port");
	}

	private static void checkVideoSlider() {
		GameSettings settings = new GameSettings();
		GuiVideoSettings screen = new GuiVideoSettings(null, settings);
		GuiSlider slider = new GuiSlider(0, 0, 0, EnumOptions.SENSITIVITY, "Test Slider", 0.5F);
		slider.dragging = true;
		screen.actionPerformed(slider);
		require(slider.dragging, "video settings leaves the pressed slider alive for dragging");
		slider.mouseReleased(0, 0);
		require(!slider.dragging, "slider drag clears on release");
	}

	private static void checkPickBlock() {
		expect(Block.signPost, 5, Item.sign.shiftedIndex, 0);
		expect(Block.signWall, 5, Item.sign.shiftedIndex, 0);
		expect(Block.doorWood, 8, Item.doorWood.shiftedIndex, 0);
		expect(Block.doorSteel, 6, Item.doorSteel.shiftedIndex, 0);
		expect(Block.blockBed, 8, Item.bed.shiftedIndex, 0);
		expect(Block.redstoneRepeaterActive, 15, Item.redstoneRepeater.shiftedIndex, 0);
		expect(Block.redstoneWire, 15, Item.redstone.shiftedIndex, 0);
		expect(Block.stoneOvenActive, 5, Block.stoneOvenIdle.blockID, 0);
		expect(Block.oreRedstoneGlowing, 4, Block.oreRedstone.blockID, 0);
		expect(Block.stairDouble, 2, Block.stairSingle.blockID, 2);
		expect(Block.cloth, 7, Block.cloth.blockID, 7);
		require(RewindPickBlock.resolve(Block.waterStill.blockID, 0) == null, "liquid is not a pickable block");
		InventoryPlayer inventory = new InventoryPlayer(null);
		inventory.mainInventory[2] = new ItemStack(Block.cloth, 2, 1);
		inventory.mainInventory[6] = new ItemStack(Block.cloth, 3, 7);
		ItemStack existing = inventory.mainInventory[6];
		RewindPickBlock.select(inventory, Block.cloth.blockID, 7);
		require(inventory.currentItem == 6 && inventory.mainInventory[6] == existing && existing.stackSize == 3,
			"selects existing hotbar variant without moving or creating items");
	}

	private static void expect(Block clicked, int metadata, int itemId, int damage) {
		ItemStack result = RewindPickBlock.resolve(clicked.blockID, metadata);
		require(result != null && result.itemID == itemId && result.getItemDamage() == damage,
			"pick-block mismatch for block " + clicked.blockID + " metadata " + metadata);
	}

	private static void checkPoisonHearts() throws Exception {
		BufferedImage normal;
		try(InputStream stream = RewindClientUiProbe.class.getResourceAsStream(RewindAtlasArt.HUD_ICONS)) {
			normal = ImageIO.read(stream);
		}
		BufferedImage poisoned = RewindAtlasArt.addToAtlas(RewindAtlasArt.POISONED_HUD_ICONS, normal, null);
		for(int frame = 0; frame < 4; ++frame) {
			boolean green = false;
			for(int y = 0; y < 9; ++y) {
				for(int x = 52 + frame * 9; x < 61 + frame * 9; ++x) {
					int pixel = poisoned.getRGB(x, y);
					require(pixel >>> 24 == normal.getRGB(x, y) >>> 24, "poison preserves heart transparency");
					green |= (pixel >>> 24) != 0 && ((pixel >> 8) & 255) > ((pixel >> 16) & 255);
				}
			}
			require(green, "each full, half and flashing heart frame is green while poisoned");
		}
		for(int y = 0; y < normal.getHeight(); ++y) {
			for(int x = 0; x < normal.getWidth(); ++x) {
				if(x < 52 || x >= 88 || y >= 9) {
					require(poisoned.getRGB(x, y) == normal.getRGB(x, y), "poison leaves other HUD icons intact");
				}
			}
		}
	}

	private static void checkArmorIcons() throws Exception {
		ImageIO.setUseCache(false);
		try(InputStream stream = RewindClientUiProbe.class.getResourceAsStream("/rewind/armor_slots.png")) {
			require(stream != null, "armor slot resource is packaged");
			BufferedImage icons = ImageIO.read(stream);
			require(icons.getWidth() == 256 && icons.getHeight() == 256, "armor atlas dimensions");
			for(int slot = 0; slot < 4; ++slot) {
				int solid = 0;
				for(int y = 0; y < 16; ++y) {
					for(int x = slot * 16; x < slot * 16 + 16; ++x) {
						if((icons.getRGB(x, y) >>> 24) != 0) {
							++solid;
						}
					}
				}
				require(solid > 30 && solid < 160, "visible silhouette and transparent padding in slot " + slot);
			}
		}
	}

	private static void require(boolean value, String message) {
		if(!value) {
			throw new AssertionError(message);
		}
	}
}
