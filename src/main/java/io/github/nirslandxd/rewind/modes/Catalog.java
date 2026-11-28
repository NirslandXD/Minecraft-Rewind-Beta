package io.github.nirslandxd.rewind.modes;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.Item;
import net.minecraft.block.Block;
import net.minecraft.client.resource.language.TranslationStorage;
import net.minecraft.item.ItemStack;

public final class Catalog {
    public static List<ItemStack> entries() {
        List<ItemStack> entries = new ArrayList<>();
        for (int id = 1; id < Item.ITEMS.length; id++) {
            if (Item.ITEMS[id] == null) continue;
            for (int damage = 0; damage < variants(id); damage++) entries.add(new ItemStack(id, 1, damage));
        }
        return entries;
    }

    private static int variants(int id) {
        switch (id) {
            case 6: case 17: case 18: return 3;
            case 35: case 351: return 16;
            case 44: return 4;
            case 263: return 2;
            default: return 1;
        }
    }

    public static String name(ItemStack stack) {
        String key = stack.getTranslationKey();
        if (key == null) return "Item " + stack.itemId;
        String translated = TranslationStorage.getInstance().get(key + ".name");
        return translated == null || translated.equals(key + ".name") ? key : translated;
    }

    public static String key(String translationKey) {
        if (translationKey == null) return "";
        int period = translationKey.indexOf('.');
        return translationKey.substring(period + 1).replace('.', '_');
    }

    public static ItemStack blockStack(int id, int metadata) {
        if (id <= 0 || id >= Block.BLOCKS.length || Item.ITEMS[id] == null) return null;
        int damage = metadata & (id == 6 || id == 17 || id == 18 ? 3 : 15);
        return new ItemStack(id, 1, damage < variants(id) ? damage : 0);
    }
}
