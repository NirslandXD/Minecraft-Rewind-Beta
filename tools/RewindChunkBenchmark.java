package net.minecraft.src;

import java.io.File;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

public final class RewindChunkBenchmark {
    private static final long SEED = 28470173L;
    private static final int WIDTH = 16;
    private static final int CYAN_ROSE_ID = 112;

    public static void main(String[] args) throws Exception {
        if(args.length != 1) {
            throw new IllegalArgumentException("Pass a new working directory");
        }
        File root = new File(args[0]);
        World world = new World(new SaveOldDir(root, "benchmark", false), "benchmark", SEED, null) {
            @Override
            protected void generateSpawnPoint() {
                this.worldInfo.setSpawnPosition(0, 64, 0);
            }
        };
        world.rand.setSeed(SEED);
        int offset = 128;
        for(int i = 0; i < 8; ++i) {
            for(int j = 0; j < 8; ++j) {
                world.getChunkFromChunkCoords(offset + i, offset + j);
            }
        }

        long[] durations = new long[WIDTH * WIDTH];
        long start = System.nanoTime();
        for(int x = 0; x < WIDTH; ++x) {
            for(int z = 0; z < WIDTH; ++z) {
                long previous = System.nanoTime();
                world.getChunkFromChunkCoords(x, z);
                durations[x * WIDTH + z] = System.nanoTime() - previous;
            }
        }
        long elapsed = System.nanoTime() - start;
        Arrays.sort(durations);

        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        ChunkProviderGenerate rawGenerator = new ChunkProviderGenerate(world, SEED);
        int cyan = 0;
        int red = 0;
        for(int x = 0; x < WIDTH - 1; ++x) {
            for(int z = 0; z < WIDTH - 1; ++z) {
                Chunk chunk = world.getChunkFromChunkCoords(x, z);
                for(byte block : chunk.blocks) {
                    if((block & 255) == CYAN_ROSE_ID) {
                        ++cyan;
                    } else if((block & 255) == 38) {
                        ++red;
                    }
                }
                digest.update(rawGenerator.provideChunk(x, z).blocks);
            }
        }
        StringBuilder fingerprint = new StringBuilder();
        for(byte octet : digest.digest()) {
            fingerprint.append(String.format(Locale.ROOT, "%02x", octet & 255));
        }
        int p95 = (int)Math.ceil(durations.length * 0.95) - 1;
        System.out.printf(Locale.ROOT, "chunks=%d total_ms=%.2f p95_ms=%.3f cyan=%d red=%d terrain_sha256=%s%n",
                durations.length, elapsed / 1_000_000.0, durations[p95] / 1_000_000.0, cyan, red, fingerprint);
    }
}
