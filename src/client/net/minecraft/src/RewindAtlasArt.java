package net.minecraft.src;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Random;
import javax.imageio.ImageIO;

final class RewindAtlasArt {
    static final String HUD_ICONS = "/gui/icons.png";
    static final String POISONED_HUD_ICONS = "/rewind/poisoned_icons.png";
    private static final int TILE_SIZE = 16;
    private static final int[] FLESH_COLORS = {
        0, 0xff543026, 0xff81543b, 0xffa2604a, 0xffbe7c5b, 0xff797342
    };
    private static final String[] FLESH_PIXELS = {
        "0000000000000000",
        "0000000111000000",
        "0000001432100000",
        "0000014335210000",
        "0000144353210000",
        "0001243332100000",
        "0013354432100000",
        "0133544332100000",
        "0143445353210000",
        "0133433535210000",
        "0012333332100000",
        "0001243221000000",
        "0000123210000000",
        "0000012100000000",
        "0000001000000000",
        "0000000000000000"
    };

    private static final int[] ROSE_COLORS = {
        0, 0xff155761, 0xff228991, 0xff51d4db, 0xff235422, 0xff398941
    };
    private static final String[] ROSE_PIXELS = {
        "0000000000000000",
        "0000000000000000",
        "0000001100000000",
        "0000013311000000",
        "0000133332100000",
        "0000123232100000",
        "0000012221000000",
        "0000001440000000",
        "0000000400554000",
        "0045400405540000",
        "0004554455400000",
        "0000444544000000",
        "0000004400000000",
        "0000004000000000",
        "0000004000000000",
        "0000004000000000"
    };

    private RewindAtlasArt() {
    }

    static String sourceTexture(String texture) {
        return POISONED_HUD_ICONS.equals(texture) ? HUD_ICONS : texture;
    }

    static BufferedImage addToAtlas(String texture, BufferedImage atlas) {
        if(POISONED_HUD_ICONS.equals(texture) && atlas != null) {
            return recolorHearts(atlas);
        }
        if(atlas == null || atlas.getWidth() != 256 || atlas.getHeight() != 256) {
            return atlas;
        }
        if(!"/gui/items.png".equals(texture) && !"/terrain.png".equals(texture)) {
            return atlas;
        }
        if(atlas.getType() != BufferedImage.TYPE_INT_ARGB) {
            BufferedImage rgba = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            rgba.setRGB(0, 0, 256, 256, atlas.getRGB(0, 0, 256, 256, null, 0, 256), 0, 256);
            atlas = rgba;
        }
        if("/gui/items.png".equals(texture)) {
            drawTile(atlas, 15, 14, "rotten_flesh", FLESH_COLORS, FLESH_PIXELS);
            drawLapisTool(atlas, 1, 6, "pickaxe");
            drawLapisTool(atlas, 2, 7, "axe");
            drawLapisTool(atlas, 3, 5, "shovel");
            drawLapisTool(atlas, 4, 8, "hoe");
        } else {
            drawTile(atlas, 4, 11, "cyan_rose", ROSE_COLORS, ROSE_PIXELS);
            drawBlock(atlas, 181, "coal_block", 0x282627, 0x151314);
            drawBlock(atlas, 189, "slime_block", 0x75c964, 0x4b9a43);
            drawBlock(atlas, 190, "redstone_block", 0xa7130e, 0x6b0a08);
            drawBlock(atlas, 191, "crying_obsidian", 0x20152b, 0x632092);
            drawWool(atlas, 1, "orange_wool");
            drawWool(atlas, 3, "light_blue_wool");
        }
        return atlas;
    }

    private static BufferedImage recolorHearts(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int[] pixels = source.getRGB(0, 0, width, height, null, 0, width);
        float[] hsb = new float[3];
        // Full and half hearts, including the two damage flash frames.
        for(int y = 0; y < 9 * height / 256; ++y) {
            for(int x = 52 * width / 256; x < 88 * width / 256; ++x) {
                int index = y * width + x;
                int pixel = pixels[index];
                if((pixel >>> 24) == 0) {
                    continue;
                }
                Color.RGBtoHSB((pixel >> 16) & 255, (pixel >> 8) & 255, pixel & 255, hsb);
                if(hsb[1] > 0) {
                    int green = Color.HSBtoRGB(0.27F, hsb[1], hsb[2] * 0.84F);
                    pixels[index] = (pixel & 0xFF000000) | (green & 0xFFFFFF);
                }
            }
        }
        BufferedImage recolored = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        recolored.setRGB(0, 0, width, height, pixels, 0, width);
        return recolored;
    }

    private static void drawWool(BufferedImage atlas, int metadata, String name) {
        BufferedImage sprite = loadSprite(name);
        if(sprite != null) {
            int tile = Block.cloth.getBlockTextureFromSideAndMetadata(0, metadata);
            atlas.setRGB((tile % 16) * TILE_SIZE, (tile / 16) * TILE_SIZE, TILE_SIZE, TILE_SIZE,
                    sprite.getRGB(0, 0, TILE_SIZE, TILE_SIZE, null, 0, TILE_SIZE), 0, TILE_SIZE);
        }
    }

    private static void drawTile(BufferedImage atlas, int column, int row, String name, int[] colors, String[] pixels) {
        BufferedImage sprite = loadSprite(name);
        for(int y = 0; y < TILE_SIZE; ++y) {
            for(int x = 0; x < TILE_SIZE; ++x) {
                int pixel = sprite == null ? colors[pixels[y].charAt(x) - '0'] : sprite.getRGB(x, y);
                atlas.setRGB(column * TILE_SIZE + x, row * TILE_SIZE + y, pixel);
            }
        }
    }

    private static void drawBlock(BufferedImage atlas, int tile, String name, int base, int accent) {
        BufferedImage sprite = loadSprite(name);
        Random random = new Random(tile);
        for(int y = 0; y < TILE_SIZE; ++y) {
            for(int x = 0; x < TILE_SIZE; ++x) {
                int color = (x + 2 * y) % 11 < 2 ? accent : base;
                int shade = random.nextInt(15) - 7;
                int pixel = sprite == null ? shade(color, shade) : sprite.getRGB(x, y);
                atlas.setRGB((tile % 16) * TILE_SIZE + x, (tile / 16) * TILE_SIZE + y, pixel);
            }
        }
    }

    private static void drawLapisTool(BufferedImage atlas, int column, int ironRow, String tool) {
        BufferedImage sprite = loadSprite("lapis_" + tool);
        for(int y = 0; y < TILE_SIZE; ++y) {
            for(int x = 0; x < TILE_SIZE; ++x) {
                int pixel;
                if(sprite != null) {
                    pixel = sprite.getRGB(x, y);
                } else {
                    pixel = atlas.getRGB(2 * TILE_SIZE + x, ironRow * TILE_SIZE + y);
                    int red = pixel >> 16 & 255;
                    int green = pixel >> 8 & 255;
                    int blue = pixel & 255;
                    if((pixel >>> 24) != 0 && Math.abs(red - green) < 18 && Math.abs(green - blue) < 18) {
                        pixel = 0xff000000 | (red / 4) << 16 | (45 + green / 3) << 8 | (72 + blue / 2);
                    }
                }
                atlas.setRGB(column * TILE_SIZE + x, 14 * TILE_SIZE + y, pixel);
            }
        }
    }

    private static int shade(int color, int amount) {
        int red = Math.max(0, (color >> 16 & 255) + amount);
        int green = Math.max(0, (color >> 8 & 255) + amount);
        int blue = Math.max(0, (color & 255) + amount);
        return 0xff000000 | red << 16 | green << 8 | blue;
    }

    private static BufferedImage loadSprite(String name) {
        try(InputStream stream = RewindAtlasArt.class.getResourceAsStream("/rewind/" + name + ".png")) {
            if(stream != null) {
                BufferedImage sprite = ImageIO.read(stream);
                if(sprite != null && sprite.getWidth() == TILE_SIZE && sprite.getHeight() == TILE_SIZE) {
                    return sprite;
                }
            }
        } catch(IOException error) {
            System.err.println("Unable to load sprite " + name + ": " + error.getMessage());
        }
        return null;
    }
}
