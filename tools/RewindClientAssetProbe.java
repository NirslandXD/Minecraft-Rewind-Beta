package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.Arrays;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

public final class RewindClientAssetProbe {
    public static void main(String[] args) throws Exception {
        checkAtlas("/terrain.png");
        checkAtlas("/gui/items.png");
        checkWireGeometry(new File(args[0]));
        checkSounds();
        System.out.println("Rewind client asset probe passed");
    }

    private static void checkAtlas(String path) throws Exception {
        TexturePackBase pack = new TexturePackBase() {};
        BufferedImage base;
        try(InputStream stream = pack.getResourceAsStream(path)) {
            base = ImageIO.read(stream);
        }
        int width = base.getWidth();
        int height = base.getHeight();
        int[] pixels = base.getRGB(0, 0, width, height, null, 0, width);
        BufferedImage extended = RewindAtlasArt.addToAtlas(path, base, pack);
        require(extended.getHeight() == 2 * height && extended.getWidth() == width, "atlas dimensions");
        require(Arrays.equals(pixels, extended.getRGB(0, 0, width, height, null, 0, width)),
                "all vanilla atlas pixels are preserved");
        require(Arrays.equals(pixels, base.getRGB(0, 0, width, height, null, 0, width)), "source atlas was never modified");

        boolean terrain = "/terrain.png".equals(path);
        for(RewindSprite sprite : RewindSprite.values()) {
            if(sprite.terrain == terrain) {
                int x = sprite.tile % 16 * 16;
                int y = sprite.tile / 16 * 16;
                int[] cell = extended.getRGB(x, y, 16, 16, null, 0, 16);
                require(Arrays.stream(cell).anyMatch(pixel -> (pixel >>> 24) != 0), "sprite exists for " + sprite.name);
            }
        }

        if(terrain) {
            BufferedImage replacement = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            replacement.setRGB(6, 8, 0xff22bb44);
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            ImageIO.write(replacement, "png", data);
            byte[] png = data.toByteArray();
            TexturePackBase custom = new TexturePackBase() {
                @Override
                public InputStream getResourceAsStream(String resource) {
                    return "/rewind/textures/block/cyan_rose.png".equals(resource)
                            ? new ByteArrayInputStream(png) : super.getResourceAsStream(resource);
                }
            };
            BufferedImage stitched = RewindAtlasArt.addToAtlas(path, base, custom);
            require(stitched.getRGB(6, 256 + 8) == 0xff22bb44, "the current texture pack can provide namespaced art");
            require(Arrays.equals(pixels, stitched.getRGB(0, 0, width, height, null, 0, width)), "pack sprite preserves vanilla");
        }
    }

    private static void checkWireGeometry(File saveRoot) throws Exception {
        World world = new World(new SaveHandler(saveRoot, "AssetProbe", true), "AssetProbe", 173L, null);
        int x = 8, y = 110, z = 8;
        world.setBlock(x, y - 1, z, Block.stone.blockID);
        world.setBlockWithNotify(x, y, z, Block.redstoneWire.blockID);
        RenderBlocks renderer = new RenderBlocks(world);
        assertTerrainUV(renderer, Block.redstoneWire, x, y, z, 164, 180);
        world.setBlock(x + 1, y - 1, z, Block.stone.blockID);
        world.setBlockWithNotify(x + 1, y, z, Block.redstoneWire.blockID);
        assertTerrainUV(renderer, Block.redstoneWire, x, y, z, 165, 181);
        world.setBlock(x, y - 1, z + 2, Block.grass.blockID);
        world.setBlockWithNotify(x, y, z + 2, Block.rewindCyanRose.blockID);
        assertTerrainUV(renderer, Block.rewindCyanRose, x, y, z + 2, RewindSprite.CYAN_ROSE.tile);
    }

    private static void assertTerrainUV(RenderBlocks renderer, Block block, int x, int y, int z, int... tiles) throws Exception {
        Tessellator tessellator = Tessellator.instance;
        Field drawing = Tessellator.class.getDeclaredField("isDrawing");
        drawing.setAccessible(true);
        tessellator.startDrawingQuads();
        try {
            require(renderer.renderBlockByRenderType(block, x, y, z), "block emitted geometry");
            int[] vertices = (int[])field(tessellator, "rawBuffer");
            int end = (Integer)field(tessellator, "rawBufferIndex");
            int[] used = new int[tiles.length];
            for(int offset = 0; offset < end; offset += 8) {
                float u = Float.intBitsToFloat(vertices[offset + 3]);
                float v = Float.intBitsToFloat(vertices[offset + 4]);
                int tile = (int)(u * 16) + 16 * (int)(v * 32);
                int match = -1;
                for(int index = 0; index < tiles.length; ++index) {
                    if(tile == tiles[index]) {
                        match = index;
                    }
                }
                require(match >= 0, "unexpected atlas tile " + tile + " for block " + block.blockID);
                ++used[match];
            }
            for(int index = 0; index < tiles.length; ++index) {
                require(used[index] > 0, "geometry uses expected tile " + tiles[index]);
            }
        } finally {
            // The test inspects the queued vertices without issuing OpenGL draw calls.
            drawing.setBoolean(tessellator, false);
        }
    }

    private static void checkSounds() throws Exception {
        SoundPool sounds = (SoundPool)field(new SoundManager(), "soundPoolSounds");
        require(sounds.numberOfSoundPoolEntries == 12, "all custom WAV samples are registered");
        for(String event : new String[] {"step", "place", "break"}) {
            for(String material : new String[] {"rewindmetal", "rewindobsidian", "rewindslime"}) {
                SoundPoolEntry sample = sounds.getRandomSoundFromSoundPool(event + "." + material);
                require(sample != null, "sound event exists for " + event + "." + material);
                try(AudioInputStream stream = AudioSystem.getAudioInputStream(sample.soundUrl)) {
                    require(stream.getFrameLength() > 2000, "sound event decodes");
                }
            }
        }
    }

    private static Object field(Object owner, String name) throws Exception {
        Field field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    private static void require(boolean passed, String message) {
        if(!passed) {
            throw new AssertionError(message);
        }
    }
}
