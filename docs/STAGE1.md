# Rewind Beta stage 1

## Changelog and gameplay

| Feature | Behavior |
| --- | --- |
| Rotten Flesh | Replaces zombie feather drops. Eating one piece heals two hearts immediately and applies 15 seconds of poison. Every 25 ticks poison can take half a heart, down to half a heart remaining. Eating another piece refreshes the timer. The timer persists in player saves. |
| Cyan Rose | Uses the Beta flower placement and survival rules. The Overworld generator attempts cyan patches with the same one-in-two chance as red roses, using a separate random stream. One Cyan Rose crafts into two cyan dye. |
| Lapis tools | Make the sword, pickaxe, axe, shovel, and hoe from lapis and sticks using their normal tool patterns. Each has 179 durability and iron-tier harvesting where relevant. The base speed on effective blocks is 4.75. The hoe retains Beta tilling and ordinary block-breaking speed. |
| Lapis Silk Touch | The pickaxe keeps stone, coal ore, lapis ore, diamond ore, redstone ore, glass, ice, and glowstone intact. The axe keeps bookshelves and leaves intact. The shovel keeps grass, snow blocks, and clay intact. Relevant tools show a Silk Touch tooltip. Other tools still yield lapis dye when harvesting lapis ore. |
| Slime Block | Pack or unpack nine slimeballs. Landing while upright bounces and clears fall damage. Sneaking uses normal fall behavior. Pistons move attached blocks with the slime, including on sticky retraction, with Beta's 12-block limit. Immovable blocks next to slime are ignored. An obstruction in the direction of motion blocks the assembly. |
| Block of Coal | Pack or unpack nine coal. Charcoal has a separate item variant and is excluded. One block burns for 16,000 furnace ticks. |
| Block of Redstone | Pack or unpack nine redstone dust. The block powers adjacent devices and dust on all six sides. |
| Crying Obsidian | Craft one from three obsidian and a water bucket in any arrangement. The water is used and the bucket remains in the grid. It uses Beta obsidian hardness and resistance, requires a diamond pickaxe, and resists pistons. |
| HUD | Hearts, armor, and bubbles share the same horizontal center. The rows stack above the hotbar at the current GUI scale. |
| Photo Mode | Toggle with F6 or the pause menu. The mode hides the HUD, held item, player name tags, selection outline, debug overlays, and achievement popups. Press F2 to save a PNG. The Controls screen can rebind both keys. Exclamation marks flag conflicts, and Esc clears a selected binding. |

The optional sprite importer uses the supplied pack's OldFoodTextures Rotten Flesh, KubeJS Cyan Rose and four Lapis tools, and ProgrammerArt storage blocks and Crying Obsidian. The pack had two Rotten Flesh sprites and no Lapis sword sprite. The OldFoodTextures version was selected as the Betafied candidate, and the sword uses a blue treatment of the base game's iron sword tile. The importer keeps the supplied sprites in the resulting personal-use JAR. The source bundle contains build logic and fallback art only.

## Verification

- Built the unmodified RetroMCP v1.2 baseline, then reconstructed, compiled, and reobfuscated the patched client and dedicated server. Repeated the build and gameplay probes from a fresh decompile using the exported source bundle and pinned inputs.
- Verified pinned input hashes, replacement JAR entries, Java 8 bytecode, Prism entrypoint classloading, patch reconstruction, and dedicated server boot and shutdown.
- Ran gameplay probes against both mapped source trees. The probes exercise recipes, bucket return, furnace fuel, redstone wire power, slime spawn collision fallback, poison persistence, lapis drops, slime bounce, and piston push and pull.
- Connected a loopback protocol client to the rebuilt dedicated server. The player consumed Rotten Flesh and the server saved both the reduced health and the active poison timer.
- Generated terrain across 225 Overworld chunks at seed 28470173. The raw block arrays had the same SHA-256 in both variants across three runs. The fork generated 31 cyan roses in the populated sample, and both variants generated 56 red roses. The terrain hash covers the raw chunk generator before decoration.

## Chunk loading benchmark

JDK 21 on the same cloud machine with a 256 MiB initial and 512 MiB maximum heap. Each run loaded 64 warm-up chunks and then timed 256 fresh chunks through the ordinary dedicated-server chunk provider, including population. Values below are the medians of three alternating runs. The per-chunk column is the median of each run's 95th percentile.

| Variant | Time for 256 chunks | Per-chunk p95 |
| --- | --- | --- |
| Unmodified Beta 1.7.3 | 1,005 ms | 6.35 ms |
| Rewind stage 1 | 1,020 ms | 6.71 ms |

Run `tools/RewindChunkBenchmark.java` against each variant's compiled mapped server tree with a new output directory. These results describe this workload only. Rendering FPS, live tick latency, and save/load throughput remain unmeasured.

## Compatibility and remaining work

Keep an unmodified copy of a world before playing it in Rewind. The existing Beta save format holds the new IDs and an optional player poison tag. Use the matched Rewind client and server for worlds with Rewind content. Vanilla clients and servers have no corresponding definitions for those IDs.

The verified client check is a classloading probe. Interactive Prism launch and visual checks across GUI scales are still pending. The original title and in-game render entrypoints remain in the generated client.

Remaining work includes Creative and Spectator modes, the F3 + F4 mode switcher, expanded inventory and input handling, controller support, the 1.20.1 block-breaking balance pass, modern chat and command suggestions, broader performance improvements, GLSL shader packs, and full regression testing with existing saves.
