package net.minecraft.src;

import com.sun.management.OperatingSystemMXBean;
import java.io.File;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.stream.Stream;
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
        SaveOldDir saves = new SaveOldDir(root, "benchmark", false);
        World world = new World(saves, "benchmark", SEED, null) {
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
        OperatingSystemMXBean os = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
        long cpuStart = os.getProcessCpuTime();
        long start = System.nanoTime();
        for(int x = 0; x < WIDTH; ++x) {
            for(int z = 0; z < WIDTH; ++z) {
                long previous = System.nanoTime();
                world.getChunkFromChunkCoords(x, z);
                durations[x * WIDTH + z] = System.nanoTime() - previous;
            }
        }
        long elapsed = System.nanoTime() - start;
        long loadCpu = os.getProcessCpuTime() - cpuStart;
        Arrays.sort(durations);

        world.saveWorld(true, null);
        long[] saveDurations = new long[7];
        long saveCpu = 0;
        for (int round = 0; round < saveDurations.length; ++round) {
            for (int x = 0; x < WIDTH; ++x) {
                for (int z = 0; z < WIDTH; ++z) {
                    world.getChunkFromChunkCoords(x, z).setChunkModified();
                }
            }
            long saveStart = System.nanoTime();
            cpuStart = os.getProcessCpuTime();
            world.saveWorld(true, null);
            saveDurations[round] = System.nanoTime() - saveStart;
            saveCpu += os.getProcessCpuTime() - cpuStart;
        }
        saves.func_22093_e();
        Arrays.sort(saveDurations);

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
        System.out.printf(Locale.ROOT, "load_cpu_ms=%.2f seven_save_cpu_ms=%.2f save_median_ms=%.2f save_p95_ms=%.2f %s%n",
                loadCpu / 1_000_000.0, saveCpu / 1_000_000.0,
                saveDurations[3] / 1_000_000.0, saveDurations[6] / 1_000_000.0, peakRss());
    }

    private static String peakRss() throws Exception {
        if (!Files.isReadable(Paths.get("/proc/self/status"))) {
            return "VmHWM unavailable";
        }
        try (Stream<String> lines = Files.lines(Paths.get("/proc/self/status"))) {
            return lines.filter(line -> line.startsWith("VmHWM:")).findFirst().orElse("VmHWM unavailable").trim();
        }
    }
}
