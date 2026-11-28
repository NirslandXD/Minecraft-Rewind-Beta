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
            int variants = 1;
            if (id == 35 || id == 351) variants = 16;
            if (id == 17 || id == 18) variants = 3;
            if (id == 43 || id == 44) variants = 4;
            for (int damage = 0; damage < variants; damage++) entries.add(new ItemStack(id, 1, damage));
        }
        return entries;
    }

    public static String name(ItemStack stack) {
        String key = stack.getTranslationKey();
        String translated = TranslationStorage.getInstance().get(key + ".name");
        return translated.equals(key + ".name") ? key : translated;
    }

    public static String key(String translationKey) {
        if (translationKey == null) return "";
        int period = translationKey.indexOf('.');
        return translationKey.substring(period + 1).replace('.', '_');
    }

    public static ItemStack blockStack(int id, int metadata) {
        if (id <= 0 || id >= Block.BLOCKS.length || Item.ITEMS[id] == null) return null;
        ItemStack stack = new ItemStack(id, 1, 0);
        if (stack.getItem().method_462()) stack.setDamage(metadata & (id == 17 || id == 18 ? 3 : 15));
        return stack;
    }
}
