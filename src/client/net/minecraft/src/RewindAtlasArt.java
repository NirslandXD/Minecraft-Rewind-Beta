package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Random;
import javax.imageio.ImageIO;

final class RewindAtlasArt {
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

    static final int POISON_HEART_OFFSET = 36;

    private RewindAtlasArt() {
    }

    static BufferedImage addToAtlas(String texture, BufferedImage atlas) {
        if(atlas == null || atlas.getWidth() != 256 || atlas.getHeight() != 256) {
            return atlas;
        }
        if(!"/gui/items.png".equals(texture) && !"/terrain.png".equals(texture) && !"/gui/icons.png".equals(texture)) {
            return atlas;
        }
        if(atlas.getType() != BufferedImage.TYPE_INT_ARGB) {
            BufferedImage rgba = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            rgba.setRGB(0, 0, 256, 256, atlas.getRGB(0, 0, 256, 256, null, 0, 256), 0, 256);
            atlas = rgba;
        }
        if("/gui/items.png".equals(texture)) {
            drawTile(atlas, 15, 14, "rotten_flesh", FLESH_COLORS, FLESH_PIXELS);
            drawLapisTool(atlas, 0, 4, "sword");
            drawLapisTool(atlas, 1, 6, "pickaxe");
            drawLapisTool(atlas, 2, 7, "axe");
            drawLapisTool(atlas, 3, 5, "shovel");
            drawLapisTool(atlas, 4, 8, "hoe");
        } else if("/gui/icons.png".equals(texture)) {
            drawPoisonHearts(atlas);
        } else {
            drawTile(atlas, 4, 11, "cyan_rose", ROSE_COLORS, ROSE_PIXELS);
            drawBlock(atlas, 181, "coal_block", 0x282627, 0x151314);
            drawBlock(atlas, 189, "slime_block", 0x75c964, 0x4b9a43);
            drawBlock(atlas, 190, "redstone_block", 0xa7130e, 0x6b0a08);
            drawBlock(atlas, 191, "crying_obsidian", 0x20152b, 0x632092);
        }
        return atlas;
    }

    private static void drawPoisonHearts(BufferedImage atlas) {
        // The four filled-heart sprites are followed by unused space on Beta's icon sheet.
        for(int y = 0; y < 9; ++y) {
            for(int x = 52; x < 88; ++x) {
                int pixel = atlas.getRGB(x, y);
                int red = pixel >> 16 & 255;
                int green = pixel >> 8 & 255;
                int blue = pixel & 255;
                int colored = (pixel & 0xff000000) | green << 16 | red * 3 / 4 << 8 | blue;
                atlas.setRGB(x + POISON_HEART_OFFSET, y, colored);
            }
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
