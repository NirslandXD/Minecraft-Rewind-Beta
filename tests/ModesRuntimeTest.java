package io.github.nirslandxd.rewind.tests;

import io.github.nirslandxd.rewind.modes.Catalog;
import io.github.nirslandxd.rewind.modes.CreativeScreen;
import io.github.nirslandxd.rewind.modes.RewindChatScreen;
import io.github.nirslandxd.rewind.modes.FlightControls;
import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalCommands;
import io.github.nirslandxd.rewind.modes.LocalModes;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Collections;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.SingleplayerInteractionManager;
import net.minecraft.class_41;
import net.minecraft.class_50;
import net.minecraft.class_81;
import net.minecraft.class_447;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.util.Session;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;

public final class ModesRuntimeTest implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        try {
            runChecks();
            System.out.println("REWIND_MODES_RUNTIME_OK");
            System.exit(0);
        } catch (Throwable error) {
            error.printStackTrace();
            System.exit(1);
        }
    }

    private static void runChecks() throws Exception {
        Minecraft client = new Minecraft(null, null, null, 640, 480, false) {
            @Override
            public void method_2102(class_447 crash) { throw new AssertionError("Client crashed"); }

            @Override
            public void run() {}
        };
        World world = new World(new net.minecraft.class_602(), "test", class_50.method_1767(0), 48123);
        ClientPlayerEntity player = new ClientPlayerEntity(client, world, new Session("BetaTester", "-"), 0);
        client.world = world;
        client.player = player;
        client.field_2807 = player;
        client.options = new GameOptions();
        client.interactionManager = new SingleplayerInteractionManager(client);
        player.field_161 = new class_41();
        player.method_1340(0.5, 100, 0.5);
        check(world.method_210(player), "player registered in the world");
        LocalCommands source = new LocalCommands(client);
        check(world.method_149(player.x, player.y, player.z, -1) == player, "ordinary mob targeting works in Survival");

        check(!new WorldProperties(new NbtCompound()).asNbt().contains("RewindGameMode") && LocalModes.mode(world) == GameMode.SURVIVAL,
            "legacy save defaults to Survival");
        NbtCompound invalid = new NbtCompound();
        invalid.putInt("RewindGameMode", 2);
        check(!new WorldProperties(invalid).asNbt().contains("RewindGameMode"), "unsupported mode falls back to Survival");

        check(command(source, "/gamemode creative").equals("Set game mode to Creative"), "mode command");
        check(world.method_262().asNbt().getInt("RewindGameMode") == 1, "Creative writes the save tag");
        check(new WorldProperties(new WorldProperties(world.method_262().asNbt())).asNbt().getInt("RewindGameMode") == 1,
            "save round trip and dimension property copy");
        verifySave(world, player);
        check(!player.damage(null, 5), "Creative player is invulnerable");
        player.field_161.field_2535 = true;
        player.method_910();
        player.field_161.field_2535 = false;
        player.method_910();
        player.field_161.field_2535 = true;
        player.method_910();
        player.method_1340(0.5, 100, 0.5);
        double before = player.y;
        player.move(0, -1, 0);
        check(player.y > before, "double jump enables Creative flight");

        verifyCreativeScreen(client);
        check(Catalog.blockStack(35, 7).getDamage() == 7 && Catalog.blockStack(6, 9).getDamage() == 1,
            "pick-block preserves item subtypes and clears sapling growth metadata");
        check(Catalog.blockStack(44, 15).getDamage() == 0, "pick-block normalizes unsupported subtype metadata");
        verifyChatCompletion(client);
        check(command(source, "/give BetaTester 1 10").startsWith("Gave 10"), "give command");
        ItemStack held = player.inventory.getStack(0);
        check(held != null && held.count == 10, "give changes real inventory");
        check(command(source, "/time set midnight").startsWith("Set time") && world.getTime() == 18000, "time command");
        check(command(source, "/weather thunder 10").startsWith("Set weather") && world.method_262().asNbt().getBoolean("thundering"), "weather command");
        check(command(source, "/fill 0 100 0 1 100 1 1").equals("Changed 4 blocks."), "fill command");
        check(world.getBlockId(1, 100, 1) == 1, "fill updates the world");
        check(command(source, "/setblock 0 100 0 35:7").startsWith("Changed") && world.method_1778(0, 100, 0) == 7,
            "setblock keeps metadata");
        check(command(source, "/summon Pig 2 100 1").startsWith("Summoned"), "summon command");
        check(command(source, "/tp 2 100 1").equals("Teleported BetaTester"), "teleport command");

        check(LocalCommands.TREE.suggest("/gamemode sp", 12, source).contains("spectator"), "mode completion");
        check(LocalCommands.TREE.suggest("/give Bet", 9, source).contains("BetaTester"), "name completion");
        check(LocalCommands.TREE.suggest("/time query ", 12, source).contains("daytime"), "contextual completion");
        check(LocalCommands.TREE.preview("/fill", source).contains("<block>"), "argument preview");
        check(command(source, "/fill 0 0 0 120 127 120 1").contains("32,768"), "fill volume limit");
        check(command(source, "/tp 0 NaN 1").contains("Invalid coordinate"), "invalid coordinate rejected");

        check(command(source, "/gamemode spectator").equals("Set game mode to Spectator"), "Spectator command");
        player.field_161.field_2535 = false;
        player.field_161.field_2533 = 1;
        player.yaw = 0;
        player.method_1340(0.5, 100.5, 0.5);
        for (int i = 0; i < 6; i++) player.move(0, 0, 0);
        check(player.z >= 2 && player.field_1642, "Spectator moves through solid blocks");
        double oldZ = player.z;
        ((FlightControls) player).rewind$changeSpeed(1);
        player.move(0, 0, 0);
        check(player.z - oldZ > 0.25, "Spectator speed increases");
        check(!player.inventory.method_671(new ItemStack(Block.STONE)), "Spectator cannot collect an item");
        check(world.method_149(player.x, player.y, player.z, -1) == null, "mobs cannot find the Spectator");
        LivingEntity pig = null;
        for (Object entity : world.field_198) {
            if (entity instanceof LivingEntity && entity != player) pig = (LivingEntity) entity;
        }
        check(pig != null, "summoned pig present");
        ((FlightControls) player).rewind$spectate(pig);
        check(client.field_2807 == pig, "first-person Spectator camera follows the entity");
        check(command(source, "/gamemode survival").equals("Set game mode to Survival"), "Survival command");
        check(!player.field_1642 && client.field_2807 == player && player.inventory.getStack(0) == held,
            "mode change restores camera and collision while retaining inventory");
        check(!world.method_262().asNbt().contains("RewindGameMode"), "Survival save stays compatible");

        world.isRemote = true;
        check(command(source, "/gamemode creative").contains("permission"), "remote mutations are denied");
        check(!LocalCommands.TREE.suggest("/g", 2, source).contains("gamemode"), "no privileged suggestions for remote worlds");

        Class.forName(net.minecraft.client.gui.hud.InGameHud.class.getName());
        Class.forName(net.minecraft.class_555.class.getName());
        Class.forName(net.minecraft.client.render.entity.PlayerEntityRenderer.class.getName());
        Class.forName(net.minecraft.entity.mob.MobEntity.class.getName());
        Class.forName(net.minecraft.class_457.class.getName());
    }

    private static void verifyCreativeScreen(Minecraft client) throws Exception {
        check(Catalog.entries().size() > 100, "Beta items are in the catalogue");
        CreativeScreen screen = new CreativeScreen();
        screen.init(client, 320, 240);
        Method key = screenMethod(char.class, int.class);
        Method click = screenMethod(int.class, int.class, int.class);
        key.setAccessible(true);
        click.setAccessible(true);
        click.invoke(screen, 68 + 45 + 4, 45 + 8, 0);
        key.invoke(screen, '3', 0);
        key.invoke(screen, '5', 0);
        click.invoke(screen, 68 + 5, 45 + 48, 0);
        ItemStack selected = client.player.inventory.getSelectedItem();
        check(selected != null && selected.itemId == 35 && selected.count == selected.getMaxCount(),
            "Creative block category, search and full-stack selection");
        click.invoke(screen, 68 + 25, 45 + 48, 1);
        selected = client.player.inventory.getSelectedItem();
        check(selected != null && selected.itemId == 35 && selected.getDamage() == 1 && selected.count == 1,
            "select a single metadata variant by right click");
        client.player.inventory.setStack(0, null);
        screen.removed();
    }

    private static Method screenMethod(Class<?>... parameters) {
        return Arrays.stream(CreativeScreen.class.getDeclaredMethods())
            .filter(method -> Arrays.equals(method.getParameterTypes(), parameters))
            .findFirst().orElseThrow(AssertionError::new);
    }

    private static void verifyChatCompletion(Minecraft client) throws Exception {
        RewindChatScreen screen = new RewindChatScreen();
        screen.init(client, 320, 240);
        Method replace = RewindChatScreen.class.getDeclaredMethod("replace", String.class);
        Method complete = RewindChatScreen.class.getDeclaredMethod("complete");
        Method boundary = RewindChatScreen.class.getDeclaredMethod("boundary", int.class, boolean.class);
        replace.setAccessible(true);
        complete.setAccessible(true);
        boundary.setAccessible(true);
        replace.invoke(screen, "/gamemode sp");
        complete.invoke(screen);
        java.lang.reflect.Field text = Arrays.stream(net.minecraft.client.gui.screen.ChatScreen.class.getDeclaredFields())
            .filter(field -> field.getType() == String.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers()))
            .findFirst().orElseThrow(AssertionError::new);
        text.setAccessible(true);
        check(text.get(screen).equals("/gamemode spectator "), "chat inserts the contextual completion");
        check((Integer) boundary.invoke(screen, -1, true) == 10, "chat word navigation stops at argument boundary");
        screen.removed();
    }

    private static void verifySave(World world, ClientPlayerEntity player) throws Exception {
        File root = Files.createTempDirectory("rewind-saves").toFile();
        class_81 migrated = new class_81(root, "old-copy", false);
        NbtCompound legacy = new NbtCompound();
        legacy.putLong("RandomSeed", 17);
        legacy.putString("LevelName", "Beta save");
        NbtCompound level = new NbtCompound();
        level.put("Data", legacy);
        NbtIo.writeCompressed(level, new FileOutputStream(new File(root, "old-copy/level.dat")));
        WorldProperties legacyProperties = migrated.method_1737();
        check(legacyProperties != null && !legacyProperties.asNbt().contains("RewindGameMode"), "opens a legacy level.dat");
        ((io.github.nirslandxd.rewind.modes.ModeData) legacyProperties).rewind$setMode(GameMode.SPECTATOR);
        migrated.method_1732(legacyProperties);
        check(migrated.method_1737().asNbt().getInt("RewindGameMode") == 3, "migrated save persists Spectator");
        class_81 created = new class_81(root, "new-world", false);
        created.method_1733(world.method_262(), Collections.singletonList(player));
        NbtCompound restored = created.method_1737().asNbt();
        check(restored.getInt("RewindGameMode") == 1 && restored.contains("Player"), "new save retains Creative and player data");
    }

    private static String command(LocalCommands source, String input) {
        return LocalCommands.TREE.execute(input, source);
    }

    private static void check(boolean passed, String label) {
        if (!passed) throw new AssertionError(label);
    }
}
