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

        StepSound flower = Block.rewindCyanRose.stepSound;
        require("step.grass".equals(flower.func_1145_d()), "cyan rose uses grass sounds");
        StepSound coal = Block.rewindCoalBlock.stepSound;
        require("step.stone".equals(coal.func_1145_d()) && coal.getPitch() == 0.85F, "coal uses lower-pitched stone sounds");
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
