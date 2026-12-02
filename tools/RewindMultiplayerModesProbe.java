package net.minecraft.src;

import java.io.BufferedInputStream;
import java.io.BufferedWriter;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

public final class RewindMultiplayerModesProbe {
    private static final int PLATFORM_Y = 100;
    private static final int MODE_CAPABILITIES =
            PacketRewindMode.EXACT_SLOT_CAPABILITY | PacketRewindMode.CREATIVE_CURSOR_CAPABILITY
            | PacketRewindMode.INVENTORY_GESTURES_CAPABILITY | PacketRewindMode.PRECISE_PLACEMENT_CAPABILITY;

    public static void main(String[] args) throws Exception {
        Path directory = Paths.get(args[0]).toAbsolutePath();
        Path serverJar = Paths.get(args[1]).toAbsolutePath();
        Files.createDirectories(directory);
        prepareWorld(directory);
        int port;
        try (ServerSocket reservation = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            port = reservation.getLocalPort();
        }
        write(directory.resolve("server.properties"), "server-ip=127.0.0.1\nserver-port=" + port
                + "\nonline-mode=false\nspawn-animals=false\nspawn-monsters=false\nallow-flight=false\nallow-nether=false\nlevel-seed=173\n");
        write(directory.resolve("ops.txt"), "operator\n");
        Path log = directory.resolve("server-output.log");
        String java = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
        Process server = new ProcessBuilder(java, "-Xmx384M", "-jar", serverJar.toString(), "nogui")
                .directory(directory.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try (BufferedWriter commands = new BufferedWriter(new OutputStreamWriter(server.getOutputStream(), StandardCharsets.UTF_8))) {
            try {
                awaitStartup(server, log);
                checkModes(port, commands);
                checkPoison(port);
            } catch (Exception | AssertionError failure) {
                if (Files.exists(log)) {
                    System.err.println(new String(Files.readAllBytes(log), StandardCharsets.UTF_8));
                }
                throw failure;
            } finally {
                command(commands, "stop");
            }
        } finally {
            if (!server.waitFor(15, TimeUnit.SECONDS)) {
                server.destroyForcibly();
            }
        }
        System.out.println("Rewind multiplayer game mode probe passed");
    }

    private static void checkModes(int port, BufferedWriter commands) throws IOException {
        try (Peer operator = new Peer(port, "Operator", true);
             Peer guest = new Peer(port, "Guest", true)) {
            require(operator.state(0).detail == (MODE_CAPABILITIES | 1), "operator can switch modes");
            require(guest.state(0).detail == (MODE_CAPABILITIES | 0), "guest starts without mode switching permission");
            operator.acknowledgePosition();
            guest.acknowledgePosition();

            guest.send(new PacketRewindMode(PacketRewindMode.GIVE, 35 << 8, 0));
            guest.send(new PacketRewindMode(PacketRewindMode.FLIGHT, 1, 0));
            guest.send(new PacketRewindMode(PacketRewindMode.SWITCH, 1, 0));
            Packet result = guest.await("Survival authority", packet -> packet instanceof PacketRewindMode
                    || packet instanceof Packet103SetSlot && ((Packet103SetSlot)packet).myItemStack != null);
            require(result instanceof PacketRewindMode && ((PacketRewindMode)result).action == PacketRewindMode.STATE
                    && ((PacketRewindMode)result).value == 0 && ((PacketRewindMode)result).detail == (MODE_CAPABILITIES | 0),
                    "server rejects guest mode changes, flight and creative items");

            operator.send(new PacketRewindMode(PacketRewindMode.SWITCH, 1, 0));
            require(operator.state(1).detail == (MODE_CAPABILITIES | 1), "Creative starts on the ground");
            operator.send(new PacketRewindMode(PacketRewindMode.FLIGHT, 1, 0));
            require(operator.state(1).detail == (MODE_CAPABILITIES | 3), "Creative flight is authorized while allow-flight is false");
            operator.send(new PacketRewindMode(PacketRewindMode.GIVE, (35 << 8) | 15, 3));
            Packet103SetSlot slot = (Packet103SetSlot)operator.await("creative hotbar grant",
                    packet -> packet instanceof Packet103SetSlot && ((Packet103SetSlot)packet).itemSlot == 39);
            require(slot.myItemStack.itemID == 35 && slot.myItemStack.stackSize == 64
                    && slot.myItemStack.getItemDamage() == 15, "server grants the requested stack and variant");

            checkCreativeInventory(operator);
            command(commands, "tp Operator Guest");
            operator.acknowledgePosition();
            if (!guest.visiblePlayers.contains(operator.id)) {
                guest.await("operator visible", packet -> packet instanceof Packet20NamedEntitySpawn
                        && ((Packet20NamedEntitySpawn)packet).entityId == operator.id);
            }
            operator.send(new PacketRewindMode(PacketRewindMode.GIVE, (35 << 8) | 15, 3 | 16));
            Packet103SetSlot single = (Packet103SetSlot)operator.await("one wool item",
                    packet -> packet instanceof Packet103SetSlot && ((Packet103SetSlot)packet).itemSlot == 39
                            && ((Packet103SetSlot)packet).myItemStack.stackSize == 1);
            int x = (int)Math.floor(operator.x) + 2;
            int y = PLATFORM_Y + 1;
            int z = (int)Math.floor(operator.z);
            require(operator.queryBlock(x, y - 1, z).type == Block.stone.blockID, "probe has a fixed stone platform");
            operator.send(new Packet16BlockItemSwitch(3));
            operator.send(new Packet15Place(x, y - 1, z, 1, single.myItemStack));
            Packet53BlockChange placed = operator.blockChange(x, y, z, 35);
            require(placed.metadata == 15, "Creative places the granted wool variant");
            operator.send(new Packet15Place(x, y, z, 1, single.myItemStack));
            operator.blockChange(x, y + 1, z, 35);
            operator.send(new Packet14BlockDig(0, x, y + 1, z, 1));
            operator.blockChange(x, y + 1, z, 0);

            operator.send(new PacketRewindMode(PacketRewindMode.GIVE, (Block.stairSingle.blockID << 8) | 2, 4));
            Packet103SetSlot slab = (Packet103SetSlot)operator.await("wooden slab grant",
                    packet -> packet instanceof Packet103SetSlot && ((Packet103SetSlot)packet).itemSlot == 40
                            && ((Packet103SetSlot)packet).myItemStack != null);
            operator.send(new Packet16BlockItemSwitch(4));
            operator.send(new Packet15Place(x, y, z, RewindPlacement.encodeSide(5, true), slab.myItemStack));
            Packet53BlockChange upperSlab = operator.blockChange(x + 1, y, z, Block.stairSingle.blockID);
            require(upperSlab.metadata == (BlockStep.UPPER | 2), "server places the correct slab half from the encoded hit");
            operator.send(new Packet16BlockItemSwitch(3));

            operator.send(new PacketRewindMode(PacketRewindMode.SWITCH, 3, 0));
            require(operator.state(3).detail == (MODE_CAPABILITIES | 3), "Spectator has automatic flight");
            guest.await("spectator disappears", packet -> packet instanceof Packet29DestroyEntity
                    && ((Packet29DestroyEntity)packet).entityId == operator.id);
            operator.send(new PacketRewindMode(PacketRewindMode.SPECTATE, guest.id, 0));
            operator.modePacket(PacketRewindMode.CAMERA, guest.id);
            operator.send(new PacketRewindMode(PacketRewindMode.SPECTATE, -1, 0));
            operator.modePacket(PacketRewindMode.CAMERA, -1);
            operator.acknowledgePosition();

            operator.send(new Packet14BlockDig(0, x, y, z, 1));
            operator.send(new Packet15Place(x, y, z, 1, slot.myItemStack));
            operator.send(new PacketRewindMode(PacketRewindMode.GIVE, 1 << 8, 4));
            operator.send(new PacketRewindMode(PacketRewindMode.SWITCH, 3, 0));
            Packet noGrant = operator.await("spectator inventory remains locked", packet -> packet instanceof PacketRewindMode
                    || packet instanceof Packet103SetSlot && ((Packet103SetSlot)packet).itemSlot == 40);
            require(noGrant instanceof PacketRewindMode && ((PacketRewindMode)noGrant).value == 3,
                    "Spectator cannot obtain creative resources");
            require(guest.queryBlock(x, y, z).type == 35 && guest.queryBlock(x, y + 1, z).type == 0,
                    "Spectator cannot break or place blocks");
            operator.send(new PacketRewindMode(PacketRewindMode.SWITCH, 0, 0));
            require(operator.state(0).detail == (MODE_CAPABILITIES | 1), "returning to Survival clears flight");
            guest.await("former spectator reappears", packet -> packet instanceof Packet20NamedEntitySpawn
                    && ((Packet20NamedEntitySpawn)packet).entityId == operator.id);

            command(commands, "gamemode creative Guest");
            require(guest.state(1).detail == (MODE_CAPABILITIES | 0), "console can assign a mode without granting operator permissions");

            try (Peer legacy = new Peer(port, "Legacy", false)) {
                legacy.acknowledgePosition();
                command(commands, "gamemode spectator Legacy");
                legacy.send(new Packet3Chat("legacy peer remains connected"));
                legacy.await("legacy chat", packet -> packet instanceof Packet3Chat
                        && ((Packet3Chat)packet).message.contains("legacy peer remains connected"));
            }
        }
        try (Peer returning = new Peer(port, "Guest", true)) {
            require(returning.state(1).detail == (MODE_CAPABILITIES | 0), "assigned mode persists when a guest reconnects");
            returning.acknowledgePosition();
        }
    }

    private static void checkPoison(int port) throws IOException, InterruptedException {
        try (Peer operator = new Peer(port, "Operator", true)) {
            operator.state(0);
            operator.acknowledgePosition();
            operator.send(new PacketRewindMode(PacketRewindMode.SWITCH, 1, 0));
            operator.state(1);
            int hotbar = 2;
            operator.send(new PacketRewindMode(PacketRewindMode.GIVE,
                    Item.rewindRottenFlesh.shiftedIndex << 8, hotbar | 16));
            Packet103SetSlot food = (Packet103SetSlot) operator.await("rotten flesh granted",
                    packet -> packet instanceof Packet103SetSlot
                            && ((Packet103SetSlot) packet).itemSlot == 36 + hotbar
                            && ((Packet103SetSlot) packet).myItemStack != null
                            && ((Packet103SetSlot) packet).myItemStack.itemID == Item.rewindRottenFlesh.shiftedIndex);

            operator.send(new PacketRewindMode(PacketRewindMode.SWITCH, 0, 0));
            operator.state(0);
            operator.send(new Packet16BlockItemSwitch(hotbar));
            operator.send(new Packet15Place(-1, -1, -1, 255, food.myItemStack));
            operator.modePacket(PacketRewindMode.POISON, 1);
            Thread.sleep(1500);
            operator.send(new Packet10Flying(true));
            operator.await("poison damages a player on a Peaceful server",
                    packet -> packet instanceof Packet8UpdateHealth && ((Packet8UpdateHealth) packet).healthMP < 20);
            operator.send(new PacketRewindMode(PacketRewindMode.SWITCH, 1, 0));
            operator.state(1);
            operator.modePacket(PacketRewindMode.POISON, 0);
        }
    }

    private static void checkCreativeInventory(Peer operator) throws IOException {
        int hotbarIndex = 5;
        int windowSlot = 36 + hotbarIndex;
        int blackWool = 35 << 8 | 15;
        operator.send(new PacketRewindMode(PacketRewindMode.GIVE, blackWool,
                PacketRewindMode.EXACT_SLOT | 7 << 4 | hotbarIndex));
        Packet103SetSlot exact = (Packet103SetSlot) operator.await("exact Creative stack",
                packet -> packet instanceof Packet103SetSlot && ((Packet103SetSlot) packet).itemSlot == windowSlot);
        require(exact.myItemStack != null && exact.myItemStack.itemID == 35 && exact.myItemStack.getItemDamage() == 15
                && exact.myItemStack.stackSize == 7, "exact slot updates preserve count and variant");

        operator.send(new PacketRewindMode(PacketRewindMode.CURSOR, blackWool, 3));
        acceptInventoryClick(operator, windowSlot, 1, new ItemStack(35, 7, 15), (short) 11);
        acceptInventoryClick(operator, windowSlot, 1, new ItemStack(35, 8, 15), (short) 12);

        operator.send(new PacketRewindMode(PacketRewindMode.CURSOR, 0, 0));
        operator.send(new PacketRewindMode(PacketRewindMode.GIVE, 0, PacketRewindMode.EXACT_SLOT | hotbarIndex));
        Packet103SetSlot cleared = (Packet103SetSlot) operator.await("cleared Creative stack",
                packet -> packet instanceof Packet103SetSlot && ((Packet103SetSlot) packet).itemSlot == windowSlot);
        require(cleared.myItemStack == null, "exact slot updates can clear a stack");
        acceptInventoryClick(operator, 39, RewindInventoryActions.CLONE, new ItemStack(35, 64, 15), (short) 21);
        Packet103SetSlot cursor = (Packet103SetSlot) operator.await("cloned wool on the cursor",
                packet -> packet instanceof Packet103SetSlot && ((Packet103SetSlot) packet).itemSlot == -1);
        require(cursor.myItemStack != null && cursor.myItemStack.stackSize == 64, "server synchronizes Creative cloning");
        acceptInventoryClick(operator, RewindInventoryActions.OUTSIDE, RewindInventoryActions.DRAG_LEFT, null, (short) 22);
        acceptInventoryClick(operator, 9, RewindInventoryActions.DRAG_ADD, null, (short) 23);
        acceptInventoryClick(operator, 10, RewindInventoryActions.DRAG_ADD, null, (short) 24);
        acceptInventoryClick(operator, RewindInventoryActions.OUTSIDE, RewindInventoryActions.DRAG_END,
                new ItemStack(35, 64, 15), (short) 25);
        Packet104WindowItems drag = (Packet104WindowItems) operator.await("drag result",
                packet -> packet instanceof Packet104WindowItems && ((Packet104WindowItems) packet).windowId == 0);
        require(drag.itemStack[9] != null && drag.itemStack[9].stackSize == 32
                && drag.itemStack[10] != null && drag.itemStack[10].stackSize == 32,
                "dedicated server commits the drag as one distribution");

    }

    private static void acceptInventoryClick(Peer operator, int slot, int button, ItemStack expected, short action)
            throws IOException {
        operator.send(new Packet102WindowClick(0, slot, button, false, expected, action));
        Packet106Transaction response = (Packet106Transaction) operator.await("Creative inventory transaction",
                packet -> packet instanceof Packet106Transaction && ((Packet106Transaction) packet).field_20028_b == action);
        require(response.field_20030_c, "server applies a Creative cursor item to the clicked slot");
    }

    private static void prepareWorld(Path directory) {
        SaveConverterMcRegion saves = new SaveConverterMcRegion(directory.toFile());
        World world = new World(saves.getSaveLoader("world", true), "world", 173L, null);
        world.setSpawnPoint(new ChunkCoordinates(8, PLATFORM_Y + 1, 8));
        for (int x = -5; x <= 21; ++x) {
            for (int z = -5; z <= 21; ++z) {
                world.setBlock(x, PLATFORM_Y, z, Block.stone.blockID);
                world.setBlock(x, PLATFORM_Y + 1, z, 0);
                world.setBlock(x, PLATFORM_Y + 2, z, 0);
            }
        }
        world.saveWorld(true, null);
        saves.flushCache();
    }

    private static void awaitStartup(Process server, Path log) throws IOException, InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(45);
        while (server.isAlive() && System.nanoTime() < deadline) {
            if (Files.exists(log) && new String(Files.readAllBytes(log), StandardCharsets.UTF_8).contains("Done (")) {
                return;
            }
            Thread.sleep(100);
        }
        throw new IOException("Server did not start. See " + log);
    }

    private static void write(Path destination, String contents) throws IOException {
        Files.write(destination, contents.getBytes(StandardCharsets.UTF_8));
    }

    private static void command(BufferedWriter commands, String text) throws IOException {
        commands.write(text);
        commands.newLine();
        commands.flush();
    }

    private static void require(boolean condition, String detail) {
        if (!condition) {
            throw new AssertionError(detail);
        }
    }

    private static final class Peer implements AutoCloseable {
        private final Socket socket;
        private final DataInputStream input;
        private final DataOutputStream output;
        private final boolean supportsModes;
        final Set<Integer> visiblePlayers = new HashSet<Integer>();
        final int id;
        double x;
        double feetY;
        double z;

        Peer(int port, String username, boolean supportsModes) throws IOException {
            this.supportsModes = supportsModes;
            this.socket = new Socket("127.0.0.1", port);
            this.socket.setSoTimeout(10_000);
            this.input = new DataInputStream(new BufferedInputStream(this.socket.getInputStream()));
            this.output = new DataOutputStream(this.socket.getOutputStream());
            try {
                this.send(new Packet2Handshake(username));
                this.await("handshake", packet -> packet instanceof Packet2Handshake);
                Packet1Login login = new Packet1Login(username, 14);
                if (supportsModes) {
                    login.mapSeed = PacketRewindMode.LOGIN_MAGIC;
                }
                this.send(login);
                Packet1Login reply = (Packet1Login)this.await("login", packet -> packet instanceof Packet1Login);
                require(supportsModes == PacketRewindMode.LOGIN_REPLY.equals(reply.username), "server negotiates mode support");
                this.id = reply.protocolVersion;
            } catch (IOException | RuntimeException | Error failure) {
                this.close();
                throw failure;
            }
        }

        void send(Packet packet) throws IOException {
            Packet.writePacket(packet, this.output);
            this.output.flush();
        }

        void acknowledgePosition() throws IOException {
            Packet10Flying position = (Packet10Flying)this.await("server position", packet -> packet instanceof Packet13PlayerLookMove);
            this.x = position.xPosition;
            this.feetY = position.stance;
            this.z = position.zPosition;
            position.stance = position.yPosition;
            position.yPosition = this.feetY;
            this.send(position);
        }

        Packet53BlockChange queryBlock(int x, int y, int z) throws IOException {
            this.send(new Packet14BlockDig(3, x, y, z, 1));
            return this.blockChange(x, y, z, -1);
        }

        Packet53BlockChange blockChange(int x, int y, int z, int expectedBlock) throws IOException {
            return (Packet53BlockChange)this.await("block update at " + x + ", " + y + ", " + z + " with type " + expectedBlock, packet -> {
                if (!(packet instanceof Packet53BlockChange)) return false;
                Packet53BlockChange update = (Packet53BlockChange)packet;
                return update.xPosition == x && update.yPosition == y && update.zPosition == z
                        && (expectedBlock < 0 || update.type == expectedBlock);
            });
        }

        PacketRewindMode state(int value) throws IOException {
            return this.modePacket(PacketRewindMode.STATE, value);
        }

        PacketRewindMode modePacket(int action, int value) throws IOException {
            return (PacketRewindMode)this.await("mode action " + action + " with value " + value,
                    packet -> packet instanceof PacketRewindMode && ((PacketRewindMode)packet).action == action
                            && ((PacketRewindMode)packet).value == value);
        }

        Packet await(String name, Predicate<Packet> filter) throws IOException {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            try {
                while (System.nanoTime() < deadline) {
                    Packet packet = Packet.readPacket(this.input, false);
                    if (packet == null || packet instanceof Packet255KickDisconnect) {
                        throw new IOException("Disconnected while waiting for " + name
                                + (packet == null ? "" : ": " + ((Packet255KickDisconnect)packet).reason));
                    }
                    require(this.supportsModes || !(packet instanceof PacketRewindMode), "legacy peers receive no mode packets");
                    if (packet instanceof Packet20NamedEntitySpawn) {
                        this.visiblePlayers.add(((Packet20NamedEntitySpawn)packet).entityId);
                    } else if (packet instanceof Packet29DestroyEntity) {
                        this.visiblePlayers.remove(((Packet29DestroyEntity)packet).entityId);
                    }
                    if (filter.test(packet)) {
                        return packet;
                    }
                }
            } catch (java.net.SocketTimeoutException timeout) {
                throw new IOException("Timed out waiting for " + name, timeout);
            }
            throw new IOException("Timed out waiting for " + name);
        }

        @Override
        public void close() throws IOException {
            this.socket.close();
        }
    }
}
