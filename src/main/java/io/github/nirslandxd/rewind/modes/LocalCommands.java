package io.github.nirslandxd.rewind.modes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.Item;
import net.minecraft.block.Block;
import net.minecraft.class_206;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;

public final class LocalCommands implements CommandTree.Source {
    public static final CommandTree TREE = new CommandTree();
    private static final List<String> ENTITIES = Arrays.asList("Pig", "Sheep", "Cow", "Chicken", "Squid", "Wolf",
        "Creeper", "Skeleton", "Spider", "Giant", "Zombie", "Slime", "Ghast", "PigZombie", "Boat", "Minecart",
        "PrimedTnt", "Arrow", "Snowball");

    private final Minecraft minecraft;

    public LocalCommands(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    @Override
    public int permissionLevel() {
        return minecraft.player != null && minecraft.world != null && !minecraft.world.isRemote ? 2 : 0;
    }

    @Override
    public List<String> candidates(String argument) {
        switch (argument) {
            case "player": return Collections.singletonList(minecraft.player.name);
            case "destination": return Arrays.asList(minecraft.player.name, "~");
            case "entity": return ENTITIES;
            case "item":
                List<String> items = new ArrayList<>();
                for (Item item : Item.ITEMS) {
                    if (item != null) items.add(Catalog.key(item.getTranslationKey()));
                }
                return items;
            case "block":
                List<String> blocks = new ArrayList<>();
                blocks.add("air");
                for (Block block : Block.BLOCKS) {
                    if (block != null) blocks.add(Catalog.key(block.method_1597()));
                }
                return blocks;
            case "x": case "y": case "z": return Collections.singletonList("~");
            default: return Collections.emptyList();
        }
    }

    @Override
    public String run(String command, List<String> args) {
        if (permissionLevel() < 2) throw error("This command needs local world authority.");
        World world = minecraft.world;
        PlayerEntity player = minecraft.player;
        switch (command) {
            case "gamemode":
                if (args.size() == 2) player(args.get(1));
                for (GameMode mode : GameMode.values()) {
                    if (mode.commandName().equalsIgnoreCase(args.get(0))) {
                        setMode(mode);
                        return "Set game mode to " + mode.label;
                    }
                }
                throw error("Expected survival, creative or spectator.");
            case "give":
                PlayerEntity recipient = player(args.get(0));
                ItemStack stack = new ItemStack(registryId(args.get(1), false), 1, 0);
                int count = args.size() == 3 ? integer(args.get(2), 1, stack.getMaxCount() * 100) : 1;
                int remaining = count;
                while (remaining > 0) {
                    stack = new ItemStack(stack.itemId, Math.min(remaining, stack.getMaxCount()), 0);
                    remaining -= stack.count;
                    recipient.inventory.method_671(stack);
                    if (stack.count > 0) recipient.method_509(stack, false);
                }
                return "Gave " + count + " " + Catalog.name(stack) + " to " + recipient.name;
            case "tp":
                if (args.size() == 1) {
                    PlayerEntity target = player(args.get(0));
                    player.method_1341(target.x, target.y, target.z, target.yaw, target.pitch);
                } else {
                    player.method_1341(coordinate(args.get(0), player.x), coordinate(args.get(1), player.y),
                        coordinate(args.get(2), player.z), player.yaw, player.pitch);
                }
                player.velocityX = player.velocityY = player.velocityZ = 0;
                return "Teleported " + player.name;
            case "time": return time(world, args.get(0), args.get(1));
            case "weather": return weather(world.method_262(), args);
            case "kill":
                PlayerEntity victim = args.isEmpty() ? player : player(args.get(0));
                victim.health = 0;
                victim.method_938(null);
                return "Killed " + victim.name;
            case "summon":
                String entityName = null;
                for (String name : ENTITIES) {
                    if (name.equalsIgnoreCase(args.get(0))) entityName = name;
                }
                if (entityName == null) throw error("Unknown entity " + args.get(0));
                double x = args.size() == 1 ? player.x : coordinate(args.get(1), player.x);
                double y = args.size() == 1 ? player.y : coordinate(args.get(2), player.y);
                double z = args.size() == 1 ? player.z : coordinate(args.get(3), player.z);
                Entity entity = class_206.method_732(entityName, world);
                if (entity == null) throw error("Unable to create " + entityName);
                entity.method_1341(x, y, z, 0, 0);
                if (!world.method_210(entity)) throw error("Unable to summon outside a loaded chunk.");
                return "Summoned " + entityName;
            case "setblock":
            case "fill": return editBlocks(world, player, args);
            default: throw error("Unknown command " + command);
        }
    }

    public void setMode(GameMode mode) {
        if (permissionLevel() < 2) throw error("You lack permission to change game mode.");
        PlayerEntity player = minecraft.player;
        GameMode previous = LocalModes.mode(player);
        if (mode == previous) return;
        if (previous == GameMode.SPECTATOR) {
            ((FlightControls) player).rewind$spectate(null);
            for (int step = 0; step < 128 && !player.world.method_190(player, player.boundingBox).isEmpty(); step++) {
                player.method_1340(player.x, player.y + 1, player.z);
            }
        }
        if (mode == GameMode.SPECTATOR) {
            if (player.field_1595 != null) player.method_1376(null);
            if (player.method_943()) player.method_497(true, true, false);
        }
        player.field_1642 = mode == GameMode.SPECTATOR;
        player.velocityX = player.velocityY = player.velocityZ = 0;
        minecraft.interactionManager.method_1705();
        ((ModeData) minecraft.world.method_262()).rewind$setMode(mode);
    }

    private PlayerEntity player(String name) {
        if (minecraft.player.name.equalsIgnoreCase(name)) return minecraft.player;
        throw error("Unknown player " + name);
    }

    private static String editBlocks(World world, PlayerEntity player, List<String> args) {
        boolean fill = args.size() == 7;
        int x1 = blockCoordinate(args.get(0), player.x, false);
        int y1 = blockCoordinate(args.get(1), player.y, true);
        int z1 = blockCoordinate(args.get(2), player.z, false);
        int x2 = fill ? blockCoordinate(args.get(3), player.x, false) : x1;
        int y2 = fill ? blockCoordinate(args.get(4), player.y, true) : y1;
        int z2 = fill ? blockCoordinate(args.get(5), player.z, false) : z1;
        String[] block = args.get(fill ? 6 : 3).split(":", -1);
        if (block.length > 2) throw error("Expected a Beta block name or ID with optional :data.");
        int id = registryId(block[0], true);
        int data = block.length == 2 ? integer(block[1], 0, 15) : 0;
        long volume = (Math.abs((long) x1 - x2) + 1) * (Math.abs((long) y1 - y2) + 1)
            * (Math.abs((long) z1 - z2) + 1);
        if (volume > 32768) throw error("The region exceeds 32,768 blocks.");
        int changed = 0;
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    if (world.method_154(x, y, z, id, data)) {
                        world.method_243(x, y, z);
                        world.method_244(x, y, z, id);
                        changed++;
                    }
                }
            }
        }
        return "Changed " + changed + " blocks.";
    }

    private static String time(World world, String operation, String value) {
        long now = world.getTime();
        switch (operation) {
            case "query":
                switch (value) {
                    case "daytime": return "Daytime " + Math.floorMod(now, 24000);
                    case "gametime": return "Game time " + now;
                    case "day": return "Day " + Math.floorDiv(now, 24000);
                    default: throw error("Expected daytime, gametime or day.");
                }
            case "set":
                switch (value) {
                    case "day": now = 1000; break;
                    case "noon": now = 6000; break;
                    case "night": now = 13000; break;
                    case "midnight": now = 18000; break;
                    default: now = integer(value, 0, Integer.MAX_VALUE);
                }
                break;
            case "add":
                int ticks = integer(value, 0, Integer.MAX_VALUE);
                if (now > Long.MAX_VALUE - ticks) throw error("World time is at its limit.");
                now += ticks;
                break;
            default: throw error("Expected set, add or query.");
        }
        world.setTime(now);
        return "Set time to " + now;
    }

    private static String weather(WorldProperties world, List<String> args) {
        String state = args.get(0);
        if (!Arrays.asList("clear", "rain", "thunder").contains(state)) throw error("Expected clear, rain or thunder.");
        int duration = (args.size() == 2 ? integer(args.get(1), 1, 1000000) : 300) * 20;
        world.setRaining(!"clear".equals(state));
        world.setThundering("thunder".equals(state));
        world.setRainTime(duration);
        world.getThunderTime(duration);
        return "Set weather to " + state;
    }

    private static int registryId(String key, boolean blocksOnly) {
        if (blocksOnly) {
            if (key.equals("air") || key.equals("0")) return 0;
            for (Block block : Block.BLOCKS) {
                if (block != null && (key.equals(String.valueOf(block.id))
                    || key.equalsIgnoreCase(Catalog.key(block.method_1597())))) return block.id;
            }
        } else {
            for (int id = 1; id < Item.ITEMS.length; id++) {
                Item item = Item.ITEMS[id];
                if (item != null && (key.equals(String.valueOf(id))
                    || key.equalsIgnoreCase(Catalog.key(item.getTranslationKey())))) return id;
            }
        }
        throw error("Unknown " + (blocksOnly ? "block " : "item ") + key);
    }

    private static int blockCoordinate(String text, double origin, boolean height) {
        double value = Math.floor(coordinate(text, Math.floor(origin)));
        if (height && (value < 0 || value >= 128)) throw error("Block height must be between 0 and 127.");
        return (int) value;
    }

    private static double coordinate(String text, double origin) {
        try {
            boolean relative = text.startsWith("~");
            double value = relative ? origin + (text.length() == 1 ? 0 : Double.parseDouble(text.substring(1)))
                : Double.parseDouble(text);
            if (Double.isFinite(value) && Math.abs(value) < 30000000) return value;
        } catch (NumberFormatException ignored) {
        }
        throw error("Invalid coordinate " + text);
    }

    private static int integer(String text, int min, int max) {
        try {
            int value = Integer.parseInt(text);
            if (value >= min && value <= max) return value;
        } catch (NumberFormatException ignored) {
        }
        throw error("Expected an integer between " + min + " and " + max + ".");
    }

    private static IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message);
    }
}
