package net.minecraft.src;

import java.lang.reflect.Field;
import paulscode.sound.SoundBuffer;
import paulscode.sound.codecs.CodecWav;

public final class RewindClientSoundProbe {
    public static void main(String[] args) throws Exception {
        Field soundsField = SoundManager.class.getDeclaredField("soundPoolSounds");
        soundsField.setAccessible(true);
        SoundPool sounds = (SoundPool)soundsField.get(new SoundManager());
        require(sounds.numberOfSoundPoolEntries == 12, "all bundled sound variants are registered");
        checkBlock(sounds, Block.rewindRedstoneBlock, "rewindmetal");
        checkBlock(sounds, Block.rewindCryingObsidian, "rewindobsidian");
        checkBlock(sounds, Block.rewindSlimeBlock, "rewindslime");

        require("step.rewindgrass".equals(Block.rewindCyanRose.stepSound.func_1145_d()), "cyan rose uses modern grass");
        require("step.rewindstone".equals(Block.rewindCoalBlock.stepSound.func_1145_d()), "coal uses modern stone");
        require(Block.rewindRedstoneBlock.stepSound.getPitch() == 1.5F, "redstone preserves the metal pitch");
        require(RewindBlockSound.forBlock(Block.cloth, 1) == RewindBlockSound.WOOL
                && RewindBlockSound.forBlock(Block.cloth, 3) == RewindBlockSound.WOOL
                && RewindBlockSound.forBlock(Block.cloth, 2) == Block.cloth.stepSound, "only the two Rewind wool colors change");
        require("step.grass".equals(RewindClientBlockSounds.fallback("place.rewindgrass")), "vanilla grass fallback");
        require(RewindClientBlockSounds.find(sounds, "place.rewindmetal") != null, "bundled sound works without a downloaded sample");
        require(RewindClientBlockSounds.class.getResource("/rewind/block-sounds.txt") != null, "modern sound manifest is packaged");
        require("random.glass".equals(RewindBlockSound.breakSound(Block.glass.stepSound, "random.glass")),
                "the vanilla glass break sound passes through");
        System.out.println("Rewind client sound probe passed");
    }

    private static void checkBlock(SoundPool sounds, Block block, String material) {
        StepSound sound = block.stepSound;
        checkEvent(sounds, sound.func_1145_d(), "step." + material);
        checkEvent(sounds, RewindBlockSound.place(sound, sound.func_1145_d()), "place." + material);
        checkEvent(sounds, RewindBlockSound.breakSound(sound, sound.stepSoundDir()), "break." + material);
    }

    private static void checkEvent(SoundPool sounds, String event, String expected) {
        require(expected.equals(event), "expected " + expected + ", got " + event);
        SoundPoolEntry sample = sounds.getRandomSoundFromSoundPool(event);
        require(sample != null, "sample is registered for " + event);

        CodecWav codec = new CodecWav();
        try {
            require(codec.initialize(sample.soundUrl), "WAV codec can open " + event);
            SoundBuffer buffer = codec.readAll();
            require(buffer != null && buffer.audioData.length > 0, "WAV codec decodes " + event);
        } finally {
            codec.cleanup();
        }
    }

    private static void require(boolean passed, String message) {
        if(!passed) {
            throw new AssertionError(message);
        }
    }
}
