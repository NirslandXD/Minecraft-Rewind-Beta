package net.minecraft.src;

import java.util.Locale;
import net.minecraft.client.Minecraft;

final class RewindLocalCommands {
   private static final int TICKS_PER_DAY = 24000;
   // Beta's chunk cache packs 15 coordinate bits plus a sign per axis.
   private static final int WORLD_LIMIT = 524000;
   private static final int BUILD_HEIGHT = 128;
   private static final String[] SUMMON_TYPES = {
      "Creeper", "Skeleton", "Spider", "Giant", "Zombie", "Slime", "Ghast", "PigZombie",
      "Pig", "Sheep", "Cow", "Chicken", "Squid", "Wolf", "Boat", "Minecart", "PrimedTnt"
   };

   private RewindLocalCommands() {
   }

   static void execute(Minecraft mc, String message) {
      if (!mc.rewindModes.localCheatsEnabled()) {
         mc.thePlayer.addChatMessage(RewindClientModes.CHEATS_DISABLED);
         return;
      }

      String[] words = message.substring(1).trim().split("\\s+");
      String commandName = words[0];
      Command command = Command.find(commandName);
      if (command == null) {
         mc.thePlayer.addChatMessage(commandName.isEmpty() ? "Enter a command. Try /help." : "Unknown command: /" + words[0] + ". Try /help.");
         return;
      }

      String result;
      try {
         result = run(mc, command, words);
      } catch (CommandError error) {
         result = error.getMessage();
      }
      mc.thePlayer.addChatMessage(result);
   }

   private static String run(Minecraft mc, Command command, String[] words) {
      EntityPlayerSP player = mc.thePlayer;
      World world = mc.theWorld;
      switch (command) {
         case HELP:
            requireUsage(command, words.length <= 2);
            if (words.length == 1) {
               return "Commands: /help, /gamemode, /time, /summon, /tp, /give, /weather, /setworldspawn, /seed. Use /help <command> for syntax.";
            }
            String name = words[1].startsWith("/") ? words[1].substring(1) : words[1];
            Command topic = Command.find(name);
            return topic == null ? "Unknown command: /" + name + ". Try /help." : topic.usage;
         case GAMEMODE:
            RewindGameMode mode = words.length == 2 ? RewindGameMode.parse(words[1]) : null;
            requireUsage(command, mode != null);
            return mc.rewindModes.requestMode(mode) ? "Game mode set to " + mode.label + "." : "Cannot switch game modes right now.";
         case TIME:
            return changeTime(world, words);
         case SUMMON:
            return summon(world, player, words);
         case TP:
            requireUsage(command, words.length == 4);
            Position target = Position.read(player, words, 1, WORLD_LIMIT);
            if (player.isPlayerSleeping()) {
               player.wakeUpPlayer(false, true, true);
            }
            if (player.ridingEntity != null) {
               player.mountEntity(null);
            }
            mc.rewindModes.clearCamera();
            player.ySize = 0.0F;
            player.setLocationAndAngles(target.x, target.y, target.z, player.rotationYaw, player.rotationPitch);
            player.motionX = player.motionY = player.motionZ = 0.0;
            player.fallDistance = 0.0F;
            world.joinEntityInSurroundings(player);
            return "Teleported to " + target.x + ", " + target.y + ", " + target.z + ".";
         case GIVE:
            return give(player, words);
         case WEATHER:
            return changeWeather(world, words);
         case SETWORLDSPAWN:
            requireUsage(command, words.length == 1 || words.length == 4);
            if (world.worldProvider.worldType != 0) {
               throw new CommandError("World spawn can only be set in the Overworld.");
            }
            Position spawn = Position.read(player, words, 1, BUILD_HEIGHT);
            int x = MathHelper.floor_double(spawn.x);
            int y = MathHelper.floor_double(spawn.y);
            int z = MathHelper.floor_double(spawn.z);
            if (y == 0 || world.getFirstUncoveredBlock(x, z) == 0) {
               throw new CommandError("Choose a world spawn above Y=0 in a column with solid terrain.");
            }
            world.setSpawnPoint(new ChunkCoordinates(x, y, z));
            return "World spawn set to " + x + ", " + y + ", " + z + ".";
         case SEED:
            requireUsage(command, words.length == 1);
            return "World seed: " + world.getRandomSeed();
         default:
            throw new AssertionError(command);
      }
   }

   private static String changeTime(World world, String[] words) {
      if (words.length == 2 && "query".equalsIgnoreCase(words[1])) {
         return "World time: " + world.getWorldTime() + " ticks.";
      }
      requireUsage(Command.TIME, words.length == 3);
      String action = words[1].toLowerCase(Locale.ROOT);
      long time;
      if ("set".equals(action)) {
         switch (words[2].toLowerCase(Locale.ROOT)) {
            case "day":
               time = 1000;
               break;
            case "noon":
               time = 6000;
               break;
            case "night":
               time = 13000;
               break;
            case "midnight":
               time = 18000;
               break;
            default:
               time = integer(words[2], "Time", 0, Integer.MAX_VALUE);
         }
      } else {
         requireUsage(Command.TIME, "add".equals(action));
         int ticks = integer(words[2], "Ticks", 0, Integer.MAX_VALUE);
         if (world.getWorldTime() >= Long.MAX_VALUE - ticks) {
            throw new CommandError("That time would exceed the world's clock range.");
         }
         time = world.getWorldTime() + ticks;
      }
      world.rewindSetCommandTime(time);
      return "World time set to " + time + " ticks (time of day: " + Math.floorMod(time, TICKS_PER_DAY) + ").";
   }

   private static String summon(World world, EntityPlayerSP player, String[] words) {
      requireUsage(Command.SUMMON, words.length == 2 || words.length == 5);
      String type = normalize(words[1]);
      if ("zombiepigman".equals(type) || "zombifiedpiglin".equals(type)) {
         type = "pigzombie";
      } else if ("tnt".equals(type)) {
         type = "primedtnt";
      }

      for (String id : SUMMON_TYPES) {
         if (normalize(id).equals(type)) {
            Position at = Position.read(player, words, 2, BUILD_HEIGHT);
            Entity entity = "PrimedTnt".equals(id) ? new EntityTNTPrimed(world, at.x, at.y, at.z) : EntityList.createEntityInWorld(id, world);
            if (entity == null) {
               throw new CommandError("Unable to create entity: " + id + ".");
            }
            if (!(entity instanceof EntityTNTPrimed)) {
               entity.setLocationAndAngles(at.x, at.y, at.z, player.rotationYaw, 0.0F);
            }
            world.getChunkFromBlockCoords(MathHelper.floor_double(at.x), MathHelper.floor_double(at.z));
            if (!world.entityJoinedWorld(entity)) {
               throw new CommandError("Unable to summon " + id + " at those coordinates.");
            }
            return "Summoned " + id + ".";
         }
      }
      throw new CommandError("Unknown summon type: " + words[1] + ". Try a Beta entity such as Pig, Zombie, Boat, or Minecart.");
   }

   private static String give(EntityPlayerSP player, String[] words) {
      requireUsage(Command.GIVE, words.length >= 2 && words.length <= 4);
      ItemStack itemMatch = findItem(words[1]);
      int itemId = itemMatch.itemID;
      Item item = Item.itemsList[itemId];
      int count = words.length >= 3 ? integer(words[2], "Count", 1, 64) : 1;
      int variants = RewindCreativeItems.variantCount(itemId);
      int maxDamage = Math.max(variants - 1, item.getMaxDamage());
      int damage = words.length == 4 ? integer(words[3], "Damage", 0, maxDamage) : itemMatch.getItemDamage();
      int dropped = 0;
      for (int remaining = count; remaining > 0; ) {
         int size = Math.min(remaining, item.getItemStackLimit());
         ItemStack stack = new ItemStack(itemId, size, damage);
         player.inventory.addItemStackToInventory(stack);
         if (stack.stackSize > 0) {
            dropped += stack.stackSize;
            player.dropPlayerItem(stack);
         }
         remaining -= size;
      }
      String result = "Gave " + count + " × " + itemName(new ItemStack(itemId, 1, damage)) + ".";
      return dropped == 0 ? result : result + " Dropped " + dropped + " because the inventory was full.";
   }

   private static ItemStack findItem(String input) {
      Item registered = RewindContent.getItem(input.toLowerCase(Locale.ROOT));
      if (registered != null) {
         return new ItemStack(registered);
      }
      if (input.matches("[+-]?\\d+")) {
         int id = integer(input, "Item ID", 1, Item.itemsList.length - 1);
         if (Item.itemsList[id] != null) {
            return new ItemStack(id, 1, 0);
         }
      } else {
         String name = normalize(input);
         for (int id = 1; id < Item.itemsList.length; id++) {
            int variants = RewindCreativeItems.variantCount(id);
            for (int damage = 0; damage < variants; damage++) {
               ItemStack stack = new ItemStack(id, 1, damage);
               String key = stack.getItemName();
               if (key != null && (name.equals(normalize(key.substring(key.indexOf('.') + 1))) || name.equals(normalize(itemName(stack))))) {
                  return stack;
               }
            }
            if (variants > 0) {
               String key = Item.itemsList[id].getItemName();
               if (key != null && name.equals(normalize(key.substring(key.indexOf('.') + 1)))) {
                  return new ItemStack(id, 1, 0);
               }
            }
         }
      }
      throw new CommandError("Unknown item: " + input + ".");
   }

   private static String itemName(ItemStack stack) {
      return StringTranslate.getInstance().translateNamedKey(stack.getItemName()).trim();
   }

   private static String changeWeather(World world, String[] words) {
      requireUsage(Command.WEATHER, words.length == 2 || words.length == 3);
      String weather = words[1].toLowerCase(Locale.ROOT);
      requireUsage(Command.WEATHER, "clear".equals(weather) || "rain".equals(weather) || "thunder".equals(weather));
      if (world.worldProvider.hasNoSky) {
         throw new CommandError("There is no weather in this dimension.");
      }
      int duration = words.length == 3 ? integer(words[2], "Seconds", 1, 86400) : 300;
      WorldInfo info = world.getWorldInfo();
      info.setRaining(!"clear".equals(weather));
      info.setThundering("thunder".equals(weather));
      info.setRainTime(duration * 20);
      info.setThunderTime(duration * 20);
      return "Weather set to " + weather + " for " + duration + " seconds.";
   }

   private static int integer(String value, String label, int min, int max) {
      int number;
      try {
         number = Integer.parseInt(value);
      } catch (NumberFormatException error) {
         throw new CommandError(label + " must be a whole number from " + min + " to " + max + ".");
      }
      if (number < min || number > max) {
         throw new CommandError(label + " must be a whole number from " + min + " to " + max + ".");
      }
      return number;
   }

   private static void requireUsage(Command command, boolean valid) {
      if (!valid) {
         throw new CommandError("Usage: " + command.usage);
      }
   }

   private static String normalize(String value) {
      String name = value.toLowerCase(Locale.ROOT);
      if (name.startsWith("minecraft:")) {
         name = name.substring("minecraft:".length());
      }
      return name.replaceAll("[ ._-]", "");
   }

   private enum Command {
      HELP("/help [command]"),
      GAMEMODE("/gamemode <survival|creative|spectator>"),
      TIME("/time <set <day|noon|night|midnight|ticks>|add <ticks>|query>"),
      SUMMON("/summon <entity> [x y z]"),
      TP("/tp <x> <y> <z>"),
      GIVE("/give <item name or ID> [count] [damage]"),
      WEATHER("/weather <clear|rain|thunder> [seconds]"),
      SETWORLDSPAWN("/setworldspawn [x y z]"),
      SEED("/seed");

      final String usage;

      Command(String usage) {
         this.usage = usage;
      }

      static Command find(String name) {
         if ("teleport".equalsIgnoreCase(name)) {
            return TP;
         }
         for (Command command : values()) {
            if (command.name().equalsIgnoreCase(name)) {
               return command;
            }
         }
         return null;
      }
   }

   private static final class Position {
      final double x;
      final double y;
      final double z;

      Position(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }

      static Position read(EntityPlayerSP player, String[] words, int start, int upperY) {
         double x = player.posX;
         double y = player.boundingBox.minY;
         double z = player.posZ;
         if (words.length > start) {
            x = coordinate(words[start], x);
            y = coordinate(words[start + 1], y);
            z = coordinate(words[start + 2], z);
         }
         if (!Double.isFinite(x) || !Double.isFinite(z) || Math.abs(x) >= WORLD_LIMIT || Math.abs(z) >= WORLD_LIMIT) {
            throw new CommandError("X and Z must be within the supported world border (±" + WORLD_LIMIT + ").");
         }
         if (!Double.isFinite(y) || y < (upperY == BUILD_HEIGHT ? 0 : -WORLD_LIMIT) || y >= upperY) {
            throw new CommandError(upperY == BUILD_HEIGHT ? "Y must be between 0 and 128 (exclusive)." : "Y is outside the supported coordinate range.");
         }
         return new Position(x, y, z);
      }

      private static double coordinate(String value, double origin) {
         try {
            if (value.startsWith("~")) {
               return value.length() == 1 ? origin : origin + Double.parseDouble(value.substring(1));
            }
            return Double.parseDouble(value);
         } catch (NumberFormatException error) {
            throw new CommandError("Invalid coordinate: " + value + ".");
         }
      }
   }

   private static final class CommandError extends RuntimeException {
      CommandError(String message) {
         super(message);
      }
   }
}
