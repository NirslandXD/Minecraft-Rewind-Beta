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

## Results

Three alternating runs on the same Codex Linux machine used Temurin 17.0.17 and a 256–512 MiB heap for chunk loading and saves. The reference is Stage 1 at `3e33864`. Each cell is the median of the three run-level measurements.

| Metric | Stage 1 | Bug-fix branch |
| --- | ---: | ---: |
| Generate and populate 256 fresh chunks | 1,112.86 ms | 1,165.63 ms |
| Per-chunk p95 | 7.960 ms | 10.408 ms |
| Process CPU during chunk loading | 3,380 ms | 3,140 ms |
| Seven saves, total process CPU | 1,500 ms | 1,480 ms |
| Per-save median | 198.93 ms | 197.00 ms |
| Per-save p95 | 205.32 ms | 217.15 ms |
| Process peak RSS | 300,132 KiB | 305,628 KiB |
| Idle loopback send p50 | 188.359 ms | 0.207 ms |
| Idle loopback send p95 | 194.917 ms | 0.474 ms |

The loopback probe used a fresh JVM and 30 one-byte gameplay keep-alive deliveries after five warm-ups, spaced 12 ms apart. It timed the interval between enqueueing on the mapped dedicated-server `NetworkManager` and reading the packet byte at the peer. This isolates the old writer's idle sleep and measures one-way local delivery. Internet latency, round-trip gameplay latency, and throughput under chunk load remain unmeasured.

All six terrain samples produced SHA-256 `f20b7439ef3f93af5713cd0a60ed1e9734c6613132d8e9ad55dd0414da588857` and the same sampled cyan and red flower counts (31 and 56). Chunk and save timings varied between runs. The update's median chunk p95 and save p95 were higher in this sample. The synthetic forced-save test writes the same dirty chunks on both builds. It does not estimate routine autosave stalls in an active world.

Client FPS, frame-time percentiles and the effect of Windows scheduling remain unmeasured. The Linux client classloading probe passed. A separate Java 8 windowed launch attempt did not obtain an X11 connection in this environment.
