package net.minecraft.src;

enum RewindSprite {
    CYAN_ROSE(true, 0, "cyan_rose"),
    COAL_BLOCK(true, 1, "coal_block"),
    REDSTONE_BLOCK(true, 2, "redstone_block"),
    CRYING_OBSIDIAN(true, 3, "crying_obsidian"),
    SLIME_BLOCK(true, 4, "slime_block"),
    ORANGE_WOOL(true, 5, "orange_wool"),
    LIGHT_BLUE_WOOL(true, 6, "light_blue_wool"),
    ROTTEN_FLESH(false, 0, "rotten_flesh"),
    LAPIS_PICKAXE(false, 2, "lapis_pickaxe"),
    LAPIS_AXE(false, 3, "lapis_axe"),
    LAPIS_SHOVEL(false, 4, "lapis_shovel"),
    LAPIS_HOE(false, 5, "lapis_hoe");

    final boolean terrain;
    final int tile;
    final String name;

    static {
        boolean[][] used = new boolean[2][256];
        for(RewindSprite sprite : values()) {
            int sheet = sprite.terrain ? 0 : 1;
            int slot = sprite.tile - 256;
            if(slot < 0 || slot >= used[sheet].length || used[sheet][slot]) {
                throw new IllegalStateException("Invalid atlas slot for " + sprite.name);
            }
            used[sheet][slot] = true;
        }
    }

    RewindSprite(boolean terrain, int slot, String name) {
        this.terrain = terrain;
        this.tile = 256 + slot;
        this.name = name;
    }
}
