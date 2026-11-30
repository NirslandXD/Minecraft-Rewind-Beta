package net.minecraft.src;

import java.io.File;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

public final class RewindServerMiningProbe {
    public static void main(String[] args) throws Exception {
        InetAddress loopback = InetAddress.getLoopbackAddress();
        try (ServerSocket listener = new ServerSocket(0, 1, loopback);
             Socket peer = new Socket(loopback, listener.getLocalPort());
             Socket accepted = listener.accept()) {
            WorldServer world = new WorldServer(null, new SaveOldDir(new File(args[0]), "ServerMining", true),
                    "ServerMining", 0, 173L);
            world.chunkProviderServer.loadChunk(0, 0);
            ItemInWorldManager controller = new ItemInWorldManager(world);
            EntityPlayerMP player = new EntityPlayerMP(null, world, "MiningProbe", controller);
            NetworkManager network = new NetworkManager(accepted, "MiningProbe", new NetHandler() {
                @Override
                public boolean isServerHandler() {
                    return true;
                }
            });
            new NetServerHandler(null, network, player);
            try {
                checkLastUse(world, controller, player, Item.pickaxeSteel, Item.dyePowder.shiftedIndex);
                checkLastUse(world, controller, player, Item.rewindLapisPickaxe, Block.oreLapis.blockID);
                checkLastUse(world, controller, player, Item.pickaxeWood, 0);
            } finally {
                network.networkShutdown("disconnect.closed");
            }
        }
        System.out.println("Server mining controller probe passed");
    }

    private static void checkLastUse(World world, ItemInWorldManager controller, EntityPlayer player, Item item, int dropId) {
        int x = 8;
        int y = 111;
        int z = 8;
        ItemStack worn = new ItemStack(item, 1, item.getMaxDamage());
        player.inventory.setInventorySlotContents(player.inventory.currentItem, worn);
        world.setBlockWithNotify(x, y, z, Block.oreLapis.blockID);
        int start = world.loadedEntityList.size();
        if (!controller.func_325_c(x, y, z) || world.getBlockId(x, y, z) != 0
                || player.getCurrentEquippedItem() != null) {
            throw new AssertionError("Last-use mining did not break the block and consume the tool");
        }
        int end = world.loadedEntityList.size();
        if (dropId == 0 ? end != start : end <= start) {
            throw new AssertionError("Last-use mining produced the wrong number of drops");
        }
        for (int index = start; index < end; ++index) {
            if (((EntityItem) world.loadedEntityList.get(index)).item.itemID != dropId) {
                throw new AssertionError("Last-use mining produced the wrong drop item");
            }
        }
    }
}
