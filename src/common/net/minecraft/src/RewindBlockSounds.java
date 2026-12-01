package net.minecraft.src;

final class RewindBlockSounds {
    static final String METAL = "rewindmetal";
    static final String OBSIDIAN = "rewindobsidian";
    static final String SLIME = "rewindslime";

    private RewindBlockSounds() {
    }

    static String place(Block block, String fallback) {
        return event(block, "place", fallback);
    }

    static String breakSound(Block block, String fallback) {
        return event(block, "break", fallback);
    }

    private static String event(Block block, String action, String fallback) {
        String material;
        if(block == Block.rewindRedstoneBlock) {
            material = METAL;
        } else if(block == Block.rewindCryingObsidian) {
            material = OBSIDIAN;
        } else if(block == Block.rewindSlimeBlock) {
            material = SLIME;
        } else {
            return fallback;
        }
        return action + "." + material;
    }
}
