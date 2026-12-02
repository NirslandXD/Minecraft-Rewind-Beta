package net.minecraft.src;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntFunction;

/** Names for the Rewind content installed in Beta's existing numeric registries. */
final class RewindContent {
    private static final Map<String, Integer> BLOCKS = new LinkedHashMap<String, Integer>();
    private static final Map<String, Integer> ITEMS = new LinkedHashMap<String, Integer>();

    private RewindContent() {
    }

    interface BlockFactory<T extends Block> {
        T create(int id, int tile);
    }

    static <T extends Block> T registerBlock(int id, RewindSprite sprite, BlockFactory<T> factory) {
        String key = key(sprite);
        if(!sprite.terrain || isRegistered(key) || id <= 0
                || id >= Block.blocksList.length || Block.blocksList[id] != null) {
            throw new IllegalArgumentException("Invalid block registration " + key + " at " + id);
        }
        T block = factory.create(id, sprite.tile);
        if(block != Block.blocksList[id]) {
            throw new IllegalStateException("Block factory did not install " + key + " at " + id);
        }
        BLOCKS.put(key, id);
        return block;
    }

    static Item registerItem(int id, RewindSprite sprite, IntFunction<Item> factory) {
        String key = key(sprite);
        if(sprite.terrain || isRegistered(key) || id < 0 || id >= Item.itemsList.length - 256
                || Item.itemsList[id + 256] != null) {
            throw new IllegalArgumentException("Invalid item registration " + key + " at " + id);
        }
        Item item = factory.apply(id);
        if(item != Item.itemsList[id + 256]) {
            throw new IllegalStateException("Item factory did not install " + key + " at " + id);
        }
        item.setIconIndex(sprite.tile);
        ITEMS.put(key, id + 256);
        return item;
    }

    static Block getBlock(String key) {
        Block[] blocks = Block.blocksList;
        Integer id = BLOCKS.get(key);
        return id == null ? null : blocks[id];
    }

    static Item getItem(String key) {
        Item[] items = Item.itemsList;
        Integer id = ITEMS.get(key);
        if(id == null) id = BLOCKS.get(key);
        return id == null ? null : items[id];
    }

    private static boolean isRegistered(String key) {
        return BLOCKS.containsKey(key) || ITEMS.containsKey(key);
    }

    private static String key(RewindSprite sprite) {
        return "rewind:" + sprite.name;
    }
}
