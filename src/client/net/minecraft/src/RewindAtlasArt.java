package net.minecraft.src;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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

    static final int LOGICAL_HEIGHT = 512;
    static final String HUD_ICONS = "/gui/icons.png";
    static final String POISONED_HUD_ICONS = "/rewind/poisoned_icons.png";

    private RewindAtlasArt() {
    }

    static String sourceTexture(String texture) {
        return POISONED_HUD_ICONS.equals(texture) ? HUD_ICONS : texture;
    }

    static BufferedImage addToAtlas(String texture, BufferedImage base, TexturePackBase pack) {
        if(POISONED_HUD_ICONS.equals(texture) && base != null) {
            return recolorHearts(base);
        }
        if(base == null || (!"/gui/items.png".equals(texture) && !"/terrain.png".equals(texture))) {
            return base;
        }
        boolean terrain = "/terrain.png".equals(texture);
        int width = base.getWidth();
        int height = base.getHeight();
        BufferedImage extended = new BufferedImage(width, height * 2, BufferedImage.TYPE_INT_ARGB);
        extended.setRGB(0, 0, width, height, base.getRGB(0, 0, width, height, null, 0, width), 0, width);

        Graphics2D graphics = extended.createGraphics();
        try {
            graphics.setComposite(AlphaComposite.Src);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            for(RewindSprite sprite : RewindSprite.values()) {
                if(sprite.terrain == terrain) {
                    int column = sprite.tile % 16;
                    int row = sprite.tile / 16;
                    BufferedImage art = loadSprite(pack, sprite);
                    if(art == null) {
                        art = fallback(base, sprite);
                    }
                    int x = column * width / 16;
                    int y = row * height / 16;
                    graphics.drawImage(art, x, y, (column + 1) * width / 16 - x, (row + 1) * height / 16 - y, null);
                }
            }
        } finally {
            graphics.dispose();
        }
        return extended;
    }

    private static BufferedImage fallback(BufferedImage base, RewindSprite sprite) {
        BufferedImage art = new BufferedImage(TILE_SIZE, TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
        switch(sprite) {
        case CYAN_ROSE:
            drawTile(art, ROSE_COLORS, ROSE_PIXELS);
            break;
        case ROTTEN_FLESH:
            drawTile(art, FLESH_COLORS, FLESH_PIXELS);
            break;
        case COAL_BLOCK:
            drawBlock(art, sprite.tile, 0x282627, 0x151314);
            break;
        case REDSTONE_BLOCK:
            drawBlock(art, sprite.tile, 0xa7130e, 0x6b0a08);
            break;
        case CRYING_OBSIDIAN:
            drawBlock(art, sprite.tile, 0x20152b, 0x632092);
            break;
        case SLIME_BLOCK:
            drawBlock(art, sprite.tile, 0x75c964, 0x4b9a43);
            break;
        case ORANGE_WOOL:
            copyWool(art, base, 1);
            break;
        case LIGHT_BLUE_WOOL:
            copyWool(art, base, 3);
            break;
        default:
            drawLapisTool(art, base, sprite);
        }
        return art;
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

    private static void drawTile(BufferedImage art, int[] colors, String[] pixels) {
        for(int y = 0; y < TILE_SIZE; ++y) {
            for(int x = 0; x < TILE_SIZE; ++x) {
                art.setRGB(x, y, colors[pixels[y].charAt(x) - '0']);
            }
        }
    }

    private static void drawBlock(BufferedImage art, int tile, int base, int accent) {
        Random random = new Random(tile);
        for(int y = 0; y < TILE_SIZE; ++y) {
            for(int x = 0; x < TILE_SIZE; ++x) {
                int color = (x + 2 * y) % 11 < 2 ? accent : base;
                art.setRGB(x, y, shade(color, random.nextInt(15) - 7));
            }
        }
    }

    private static void drawLapisTool(BufferedImage art, BufferedImage base, RewindSprite sprite) {
        int ironRow;
        switch(sprite) {
        case LAPIS_PICKAXE: ironRow = 6; break;
        case LAPIS_AXE: ironRow = 7; break;
        case LAPIS_SHOVEL: ironRow = 5; break;
        case LAPIS_HOE: ironRow = 8; break;
        default: throw new IllegalArgumentException(sprite.name);
        }
        for(int y = 0; y < TILE_SIZE; ++y) {
            for(int x = 0; x < TILE_SIZE; ++x) {
                int pixel = base.getRGB((2 * TILE_SIZE + x) * base.getWidth() / 256,
                        (ironRow * TILE_SIZE + y) * base.getHeight() / 256);
                int red = pixel >> 16 & 255;
                int green = pixel >> 8 & 255;
                int blue = pixel & 255;
                if((pixel >>> 24) != 0 && Math.abs(red - green) < 18 && Math.abs(green - blue) < 18) {
                    pixel = 0xff000000 | (red / 4) << 16 | (45 + green / 3) << 8 | (72 + blue / 2);
                }
                art.setRGB(x, y, pixel);
            }
        }
    }

    private static int shade(int color, int amount) {
        int red = Math.max(0, (color >> 16 & 255) + amount);
        int green = Math.max(0, (color >> 8 & 255) + amount);
        int blue = Math.max(0, (color & 255) + amount);
        return 0xff000000 | red << 16 | green << 8 | blue;
    }

    private static void copyWool(BufferedImage art, BufferedImage base, int metadata) {
        int tile = BlockCloth.vanillaColoredTile(metadata);
        for(int y = 0; y < TILE_SIZE; ++y) {
            for(int x = 0; x < TILE_SIZE; ++x) {
                int sourceX = (tile % 16 * TILE_SIZE + x) * base.getWidth() / 256;
                int sourceY = (tile / 16 * TILE_SIZE + y) * base.getHeight() / 256;
                art.setRGB(x, y, base.getRGB(sourceX, sourceY));
            }
        }
    }

    private static BufferedImage loadSprite(TexturePackBase pack, RewindSprite sprite) {
        String kind = sprite.terrain ? "block" : "item";
        String override = "/rewind/textures/" + kind + "/" + sprite.name + ".png";
        BufferedImage image = pack == null ? null : readSprite(pack.getResourceAsStream(override), override);
        String bundled = "/rewind/" + sprite.name + ".png";
        return image != null ? image : readSprite(RewindAtlasArt.class.getResourceAsStream(bundled), bundled);
    }

    private static BufferedImage readSprite(InputStream input, String path) {
        try(InputStream stream = input) {
            return stream == null ? null : ImageIO.read(stream);
        } catch(IOException error) {
            System.err.println("Unable to load sprite " + path + ": " + error.getMessage());
            return null;
        }
    }
}
