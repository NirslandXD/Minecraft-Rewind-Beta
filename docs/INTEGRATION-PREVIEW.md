# Integration preview

This preview contains the Phase 0 cloud baseline and Agent 3's singleplayer game modes, chat and commands. Build and installation instructions are in the [README](../README.md). Feature controls, changelog and implementation limitations are in the [game modes documentation](AGENT-3.md). The JAR packages original Rewind classes and configuration. The official Beta client is obtained during setup. The [asset audit](ASSETS.md) records the pack provenance and reuse decisions.

## Workstream review

| Agent | Source reviewed | Integration status |
| --- | --- | --- |
| 1 | No matching branch or PR in the repository | Implementation pending |
| 2 | No matching branch or PR in the repository | Implementation pending |
| 3 | `ea51b6e`, based on `e5a0f9e` | Modes, local chat and commands included |
| 4 | No matching branch or PR in the repository | Implementation pending |
| 5 | `agent-5/gamepad-input` at the Phase 0 commit `e5a0f9e` | Controller changes pending |
| 6 | `agent-6/rendering-shaders` at the Phase 0 commit `e5a0f9e` | Shader changes pending |

Agent 3's input, HUD and render hooks are recorded in its integration notes. The current allocation adds a local save tag and mode values. Blocks, items and packet IDs have no new allocations. Dedicated-server synchronization and permissions remain open integration work.

## Verification

| Area | Evidence |
| --- | --- |
| Compile and package | Built with the pinned dependencies and validated the Java 8 mod-only archive. |
| Launch | GitHub Actions launched the available implementation and checked a title-screen frame with software OpenGL. |
| Terrain | Compared block IDs and metadata at every height across 16 chunks per sample, using two fixed seeds in both the Overworld and Nether. Each checksum matched the original Beta client run with the same loader and terrain probe. |
| Modes and inventory | Headless runtime checks cover flight, collision, damage, pickup, camera reset, catalogue selection and inventory retention. |
| Saves | Headless checks save and reload `level.dat` for a new world and a fixture in Beta's save format. Existing region files and a full play session remain untested. |
| Chat, commands and authority | Headless checks cover completion insertion, local commands and denial of privileged actions in a simulated remote world. Dedicated-server and real multiplayer behavior remain untested. |

In-world graphical testing still needs to cover F3 + F4, HUD alignment, keyboard and mouse interactions, and screenshots. The missing workstreams block verification of new blocks, items and recipes, Rotten Flesh and Poison, lapis tools and Silk Touch, slime spawning changes, piston and redstone regressions, mining speeds, controller support, multiplayer and shader fallback. Build and test durations are available in Actions. Gameplay, rendering and stability benchmarks remain pending an integrated build and repeatable workloads.
