package net.minecraft.src;

import java.io.DataInputStream;
import java.io.File;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.Locale;

public final class RewindStabilityProbe {
    public static void main(String[] args) throws Exception {
        checkTransport();
        if (args.length != 0) {
            checkBlockEntityRecovery(new File(args[0]));
        }
    }

    private static void checkTransport() throws Exception {
        InetAddress loopback = InetAddress.getLoopbackAddress();
        try (ServerSocket listener = new ServerSocket(0, 1, loopback);
                Socket peer = new Socket(loopback, listener.getLocalPort());
                Socket local = listener.accept()) {
            peer.setSoTimeout(2500);
            NetworkManager manager = new NetworkManager(local, "Rewind transport probe", new NetHandler() {
                @Override
                public boolean isServerHandler() {
                    return false;
                }
            });
            try {
                if (Boolean.getBoolean("rewind.requireTcpNoDelay") && !local.getTcpNoDelay()) {
                    throw new IllegalStateException("TCP_NODELAY is disabled on the gameplay socket");
                }
                DataInputStream wire = new DataInputStream(peer.getInputStream());
                long[] elapsed = new long[30];
                for (int i = 0; i < elapsed.length + 5; ++i) {
                    Thread.sleep(12L);
                    long start = System.nanoTime();
                    manager.addToSendQueue(new Packet0KeepAlive());
                    if (wire.readUnsignedByte() != 0) {
                        throw new IllegalStateException("Wrong packet delivered to peer");
                    }
                    if (i >= 5) {
                        elapsed[i - 5] = System.nanoTime() - start;
                    }
                }
                Arrays.sort(elapsed);
                System.out.printf(Locale.ROOT, "loopback transport samples=%d p50=%.3fms p95=%.3fms%n",
                        elapsed.length, elapsed[elapsed.length / 2] / 1_000_000.0, elapsed[28] / 1_000_000.0);
            } finally {
                manager.networkShutdown("disconnect.closed");
            }
        }
    }

    private static void checkBlockEntityRecovery(File root) throws Exception {
        Class<?> saveType;
        try {
            saveType = Class.forName("net.minecraft.src.SaveHandler");
        } catch (ClassNotFoundException serverMappings) {
            saveType = Class.forName("net.minecraft.src.SaveOldDir");
        }
        ISaveHandler save = (ISaveHandler)saveType.getConstructor(File.class, String.class, boolean.class)
                .newInstance(root, "RewindStabilityProbe", true);
        World world = new World(save, "RewindStabilityProbe", 173L, null);
        int y = 105;
        int x = 5;
        int z = 7;
        world.setBlockWithNotify(x, y, z, Block.chest.blockID);
        world.setBlockWithNotify(x + 1, y, z, Block.chest.blockID);
        TileEntityChest chest = (TileEntityChest)world.getBlockTileEntity(x, y, z);
        chest.setInventorySlotContents(0, new ItemStack(Item.appleRed, 2));
        NBTTagCompound level = new NBTTagCompound();
        ChunkLoader.storeChunkInCompound(world.getChunkFromChunkCoords(0, 0), world, level);
        NBTTagCompound valid = new NBTTagCompound();
        chest.writeToNBT(valid);
        NBTTagCompound broken = new NBTTagCompound();
        broken.setInteger("x", x + 1);
        broken.setInteger("y", y);
        broken.setInteger("z", z);
        broken.setString("id", "Chest");
        broken.setString("Items", "recover-original-bytes");
        NBTTagList tiles = new NBTTagList();
        tiles.setTag(broken);
        tiles.setTag(valid);
        level.setTag("TileEntities", tiles);

        Chunk restored = ChunkLoader.loadChunkIntoWorldFromCompound(world, level);
        if (restored.getBlockID(x, y, z) != Block.chest.blockID
                || ((TileEntityChest)restored.getChunkBlockTileEntity(x, y, z)).getStackInSlot(0).stackSize != 2) {
            throw new IllegalStateException("A damaged adjacent tile discarded terrain or valid inventory");
        }
        NBTTagCompound roundTrip = new NBTTagCompound();
        ChunkLoader.storeChunkInCompound(restored, world, roundTrip);
        requirePreservedData(roundTrip);
        NBTTagCompound secondRoundTrip = new NBTTagCompound();
        ChunkLoader.storeChunkInCompound(ChunkLoader.loadChunkIntoWorldFromCompound(world, roundTrip), world, secondRoundTrip);
        requirePreservedData(secondRoundTrip);
        System.out.println("Block-entity recovery preserves terrain, valid inventory and the malformed raw record through two round trips.");
    }

    private static void requirePreservedData(NBTTagCompound level) {
        NBTTagList recovery = level.getTagList("RewindUnloadedTileEntities");
        if (recovery.tagCount() != 1 || !"recover-original-bytes".equals(
                ((NBTTagCompound)recovery.tagAt(0)).getCompoundTag("Data").getString("Items"))) {
            throw new IllegalStateException("Malformed tile payload was lost or duplicated");
        }
    }
}
