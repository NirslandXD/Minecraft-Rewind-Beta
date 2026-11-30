# Performance measurement

## Dedicated server

Run `tools/RewindChunkBenchmark.java` against the mapped dedicated-server classes from each build, with the matching JAR on the runtime classpath for language resources.

```sh
mkdir -p .build-tools/benchmark
javac -cp minecraft_server/bin -d .build-tools/benchmark tools/RewindChunkBenchmark.java
java -Xms256m -Xmx512m -cp .build-tools/benchmark:minecraft_server/bin:build/minecraft_server.jar \
  net.minecraft.src.RewindChunkBenchmark .build-tools/benchmark/world-1
```

Use a new world directory for each run and alternate builds on the same machine. Each run warms 64 chunks, times 256 fresh chunks, then carries out seven synchronous saves with the same chunks marked dirty. The benchmark records process CPU time for the measured work and Linux peak RSS for the process. The terrain fingerprint covers 225 undecorated chunks.

## Client and Windows MMCSS

Run the same Prism Beta 1.7.3 instance on Windows with a Java 8 runtime. Copy a fixed world, use the same camera path, resolution, render distance, graphics settings, frame cap and Java heap, and restart after each MMCSS toggle. Alternate at least five enabled and disabled runs under both idle and repeatable background CPU load. After a warm-up, record average FPS, p50/p95/p99 frame times, process CPU and peak working set. Check live registration and reversion on the same render-thread ID using a debugger or trace. Repeat with the service unavailable and confirm the client still starts and exits.

Follow the same render path on Linux and macOS to verify platform fallback. Document GPU, driver, runtime, sample size and capture tool alongside results. The linker and JAR verification establish packaging only. No Windows or graphical performance gain is claimed without measurements.
