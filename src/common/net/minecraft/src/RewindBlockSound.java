package net.minecraft.src;

final class RewindBlockSound extends StepSound {
    static final RewindBlockSound METAL = new RewindBlockSound("rewindmetal");
    static final RewindBlockSound OBSIDIAN = new RewindBlockSound("rewindobsidian");
    static final RewindBlockSound SLIME = new RewindBlockSound("rewindslime");

    final String material;

    private RewindBlockSound(String material) {
        super(material, 1.0F, 1.0F);
        this.material = material;
    }

    static String place(StepSound sound, String fallback) {
        return sound instanceof RewindBlockSound ? "place." + ((RewindBlockSound)sound).material : fallback;
    }

    static String breakSound(StepSound sound, String fallback) {
        return sound instanceof RewindBlockSound ? "break." + ((RewindBlockSound)sound).material : fallback;
    }
}
