package net.minecraft.src;

import java.util.Random;

final class RewindFlowers {
    static void populate(World world, int chunkX, int chunkZ) {
        long seed = world.getRandomSeed() ^ (341873128712L * chunkX) ^ (132897987541L * chunkZ) ^ 0x4359414eL;
        Random random = new Random(seed);
        if(random.nextInt(2) != 0) {
            return;
        }

        int x = chunkX * 16 + 8 + random.nextInt(16);
        int y = random.nextInt(128);
        int z = chunkZ * 16 + 8 + random.nextInt(16);
        new WorldGenFlowers(Block.rewindCyanRose.blockID).generate(world, random, x, y, z);
    }
}
