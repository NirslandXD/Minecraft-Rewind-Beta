package io.github.nirslandxd.rewind.tests;

import java.security.MessageDigest;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.class_50;
import net.minecraft.class_602;
import net.minecraft.world.World;

public final class TerrainParityProbe implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        try {
            for (long seed : new long[]{48123L, -987654321L}) {
                for (int dimension : new int[]{0, -1}) {
                    sample(seed, dimension);
                }
            }
            System.exit(0);
        } catch (Exception error) {
            error.printStackTrace();
            System.exit(1);
        }
    }

    private static void sample(long seed, int dimension) throws Exception {
        World world = new World(new class_602(), "terrain-probe", class_50.method_1767(dimension), seed);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        int solidOrFluid = 0;
        for (int x = -32; x < 32; x++) {
            for (int z = -32; z < 32; z++) {
                for (int y = 0; y < 128; y++) {
                    int id = world.getBlockId(x, y, z);
                    if (id != 0) solidOrFluid++;
                    digest.update((byte) id);
                    digest.update((byte) world.method_1778(x, y, z));
                }
            }
        }
        if (solidOrFluid == 0) throw new IllegalStateException("Terrain sample contains only air");
        StringBuilder hash = new StringBuilder();
        for (byte value : digest.digest()) hash.append(String.format("%02x", value & 255));
        System.out.printf("BETA_TERRAIN %d %d %s%n", seed, dimension, hash);
    }
}
