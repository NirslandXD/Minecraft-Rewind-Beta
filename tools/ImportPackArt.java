import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

class ImportPackArt {
    private static final String ROTTEN_FLESH =
            "overrides/config/paxi/resourcepacks/OldFoodTextures/assets/minecraft/textures/item/rotten_flesh.png";
    private static final String CYAN_ROSE =
            "overrides/kubejs/assets/kubejs/textures/block/cyan_rose.png";

    private static final String TOOL_ART =
            "overrides/kubejs/assets/kubejs/textures/item/";
    private static final String BLOCK_ART =
            "overrides/config/paxi/resourcepacks/ProgrammerArt/assets/minecraft/textures/block/";

    public static void main(String[] args) throws IOException {
        if(args.length != 2) {
            throw new IllegalArgumentException("Usage: java tools/ImportPackArt.java <pack.mrpack> <built-client.jar>");
        }

        Map<String, byte[]> sprites = new LinkedHashMap<>();
        try(ZipFile pack = new ZipFile(args[0])) {
            sprites.put("rotten_flesh.png", readSprite(pack, ROTTEN_FLESH));
            sprites.put("cyan_rose.png", readSprite(pack, CYAN_ROSE));
            for(String block : new String[] {"coal_block.png", "redstone_block.png", "crying_obsidian.png", "slime_block.png"}) {
                sprites.put(block, readSprite(pack, BLOCK_ART + block));
            }
            for(String tool : new String[] {"lapis_pickaxe.png", "lapis_axe.png", "lapis_shovel.png", "lapis_hoe.png"}) {
                sprites.put(tool, readSprite(pack, TOOL_ART + tool));
            }
        }

        Path target = Path.of(args[1]);
        try(FileSystem jar = FileSystems.newFileSystem(target, (ClassLoader)null)) {
            if(!Files.isRegularFile(jar.getPath("/gui/items.png"))
                    || !Files.isRegularFile(jar.getPath("/RewindAtlasArt.class"))) {
                throw new IOException("Expected a built Rewind client JAR");
            }
            Path textures = jar.getPath("/rewind/textures");
            for(Map.Entry<String, byte[]> sprite : sprites.entrySet()) {
                String name = sprite.getKey();
                boolean item = name.equals("rotten_flesh.png") || name.startsWith("lapis_");
                Path directory = textures.resolve(item ? "item" : "block");
                Files.createDirectories(directory);
                Files.write(directory.resolve(name), sprite.getValue());
            }
        }

        System.out.println("Installed the supplied Rewind artwork into " + target);
    }

    private static byte[] readSprite(ZipFile pack, String name) throws IOException {
        ZipEntry entry = pack.getEntry(name);
        if(entry == null || entry.getSize() <= 0 || entry.getSize() > 65536) {
            throw new IOException("Expected a small PNG in the pack at " + name);
        }
        try(InputStream input = pack.getInputStream(entry)) {
            byte[] sprite = input.readNBytes(65537);
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(sprite));
            if(sprite.length > 65536 || image == null || image.getWidth() != 16 || image.getHeight() != 16) {
                throw new IOException("Expected a 16 x 16 sprite at " + name);
            }
            return sprite;
        }
    }
}
