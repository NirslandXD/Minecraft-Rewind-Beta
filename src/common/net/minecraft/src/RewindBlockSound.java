package net.minecraft.src;

final class RewindBlockSound extends StepSound {
    static final RewindBlockSound STONE = new RewindBlockSound("rewindstone", 1.0F);
    static final RewindBlockSound METAL = new RewindBlockSound("rewindmetal", 1.5F);
    static final RewindBlockSound OBSIDIAN = new RewindBlockSound("rewindobsidian", 1.0F);
    static final RewindBlockSound SLIME = new RewindBlockSound("rewindslime", 1.0F);
    static final RewindBlockSound GRASS = new RewindBlockSound("rewindgrass", 1.0F);
    static final RewindBlockSound WOOL = new RewindBlockSound("rewindwool", 1.0F);

    final String material;

    private RewindBlockSound(String material, float pitch) {
        super(material, 1.0F, pitch);
        this.material = material;
    }

    static StepSound forBlock(Block block, int metadata) {
        return block == Block.cloth && (metadata == 1 || metadata == 3) ? WOOL : block.stepSound;
    }

    static StepSound at(World world, int x, int y, int z) {
        int id = world.getBlockId(x, y, z);
        return id == 0 ? null : forBlock(Block.blocksList[id], world.getBlockMetadata(x, y, z));
    }

    static String place(StepSound sound, String fallback) {
        return sound instanceof RewindBlockSound ? "place." + ((RewindBlockSound)sound).material : fallback;
    }

    static String breakSound(StepSound sound, String fallback) {
        return sound instanceof RewindBlockSound ? "break." + ((RewindBlockSound)sound).material : fallback;
    }
}
