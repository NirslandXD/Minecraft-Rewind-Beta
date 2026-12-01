package net.minecraft.src;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntFunction;

final class RewindContent {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<String, Block>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<String, Item>();

    private RewindContent() {
    }

    interface BlockFactory<T extends Block> {
        T create(int id, int tile);
    }

    static <T extends Block> T registerBlock(int id, RewindSprite sprite, BlockFactory<T> factory) {
        String key = key(sprite);
        if(!sprite.terrain || BLOCKS.containsKey(key) || id <= 0
                || id >= Block.blocksList.length || Block.blocksList[id] != null) {
            throw new IllegalArgumentException("Invalid block registration " + key + " at " + id);
        }
        T entry = factory.create(id, sprite.tile);
        BLOCKS.put(key, entry);
        return entry;
    }

    static Item registerItem(int id, RewindSprite sprite, IntFunction<Item> factory) {
        String key = key(sprite);
        int legacyId = id + 256;
        if(sprite.terrain || ITEMS.containsKey(key) || id < 0
                || id >= Item.itemsList.length - 256 || Item.itemsList[legacyId] != null) {
            throw new IllegalArgumentException("Invalid item registration " + key + " at " + id);
        }
        Item entry = factory.apply(id).setIconIndex(sprite.tile);
        ITEMS.put(key, entry);
        return entry;
    }

    static Block getBlock(String key) {
        return BLOCKS.get(key);
    }

    static Item getItem(String key) {
        return ITEMS.get(key);
    }

    private static String key(RewindSprite sprite) {
        return "rewind:" + sprite.name;
    }
}
