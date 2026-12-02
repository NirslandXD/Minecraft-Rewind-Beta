# Minecraft Rewind Beta

Rewind is a standalone Beta 1.7.3 client and dedicated server built with RetroMCP-Java v1.2. This archive contains the first gameplay milestone and the tools to reconstruct the development workspace from pinned base game inputs. Game source is reconstructed locally and the finished client is a complete replacement JAR.

| Build output | Use |
| --- | --- |
| `build/minecraft.jar` | Replace the client JAR in a clean Prism Launcher Beta 1.7.3 instance |
| `build/minecraft_server.jar` | Start the matching server with `java -jar minecraft_server.jar nogui` |

Use JDK 17 or 21 to build and Python 3.8 or newer to stage the checksum-pinned inputs. Client builds also require Zig 0.15.2 on PATH or the absolute path to its executable in `REWIND_ZIG`. The generated game classes target Java 8. Players use the existing Prism configuration. See [the stage 1 changelog and verification report](docs/STAGE1.md) for mechanics, controls, benchmarks, and remaining work.

## Quickstart

### Linux / macOS / Git Bash / Codex Cloud
```bash
# 1. Reconstruct decompiled client & server workspaces, verify pinned hashes, apply patches/additions
./scripts/setup.sh

# 2. Build complete replacement JARs (client + server) and verify JAR structure
./scripts/build.sh

# 3. Run full verification suite (lockfile, JARs, Java 8 bytecode, ClientProbe, patch round-trip, server boot test)
./scripts/verify.sh
./scripts/probe-gameplay.sh
```

### Windows (PowerShell)
```powershell
# 1. Reconstruct decompiled client & server workspaces, verify pinned hashes, apply patches/additions
.\scripts\setup.ps1

# 2. Build complete replacement JARs (client + server) and verify JAR structure
.\scripts\build.ps1

# 3. Run full verification suite
.\scripts\verify.ps1
```

---

## Game modes

Choose a starting mode and **Allow Cheats** when creating a single-player world. Cheats default to On in Creative and Off in Survival and Spectator. A manual choice takes precedence for the rest of creation. The cheats setting is saved with the world, and older worlds default to Off. The game mode is saved with each player.

Press **T** to chat and **Enter** to send. **Esc** closes chat. With cheats enabled, type `/help` to see the available commands. Hold **F3** and tap **F4** to open the mode switcher, tap **F4** to cycle, then release **F3** to apply. **Esc** cancels.

| Mode | Controls |
| --- | --- |
| Creative | Double-tap Jump to toggle flight. Use Jump and Sneak to ascend and descend. Open Inventory to search items, then click for a stack or right-click for one item. Click a hotbar slot to choose where the result goes. Sneak + Inventory opens your regular inventory. |
| Spectator | Use Jump and Sneak to ascend and descend. Scroll to adjust flight speed. Look at an entity and left-click to follow its view. Press Sneak to detach. |

On a matching dedicated server, operators can use the switcher or run `/gamemode <mode> [player]`. The server console can assign modes by supplying a player name. A player using a standard Beta client can join in Survival.

## Custom artwork

The replacement client includes the supplied artwork for the Cyan Rose, four Lapis tools, Rotten Flesh, Coal Block, Redstone Block, Slime Block, Crying Obsidian, Orange Wool, and Light Blue Wool. To use the older pack artwork instead, run the optional importer after building with JDK 17 or 21.

```bash
java tools/ImportPackArt.java /path/to/beta_rewind.mrpack build/minecraft.jar
./scripts/verify.sh
```

Run the importer again after a full rebuild. The optional input is the original `.mrpack` archive. The dedicated server needs no custom sprite files.

[Prism Launcher installation](docs/LAUNCHER_COMPATIBILITY.md)

The GitHub Actions build verifies both replacement JARs on pull requests. A manually dispatched run in a private repository uploads both under the artifact name `rewind-beta-replacement-jars`. Access to the private repository is required.

## Script Reference

| Purpose | PowerShell (Windows) | Bash (Linux / macOS / Codex Cloud) |
| --- | --- | --- |
| Full workspace setup & decompile | `.\scripts\setup.ps1 [-Force]` | `./scripts/setup.sh [--force]` |
| Apply patches & original overlays | `.\scripts\apply-patches.ps1 [-Side all\|client\|server]` | `./scripts/apply-patches.sh [all\|client\|server]` |
| Export edits to `src/patches/` | `.\scripts\export-patches.ps1 [-Side all\|client\|server]` | `./scripts/export-patches.sh [all\|client\|server]` |
| Recompile Java 8 sources | `.\scripts\compile.ps1 [-Side all\|client\|server]` | `./scripts/compile.sh [all\|client\|server]` |
| Reobfuscate modified/new classes | `.\scripts\reobf.ps1 [-Side all\|client\|server]` | `./scripts/reobf.sh [all\|client\|server]` |
| Full build (replacement JARs) | `.\scripts\build.ps1 [-Side all\|client\|server] [-ApplyPatches]` | `./scripts/build.sh [all\|client\|server] [--apply-patches]` |
| Full verification & server smoke test | `.\scripts\verify.ps1 [-SkipServerBoot]` | `./scripts/verify.sh [--skip-server-boot]` |

---

## Repository Structure

```text
config/
  options.cfg.template      # Canonical RetroMCP options (Java 8 target, fullbuild=true, separate sides)
  retromcp-lock.json        # Pinned RetroMCP v1.2 + b1.7.3 URLs & SHA-256 checksums
  b1.7.3/                   # Pinned non-proprietary mappings.tiny, exceptions.exc, version.json
src/
  patches/client/           # Tracked per-file unified diffs against minecraft/src_original
  patches/server/           # Tracked per-file unified diffs against minecraft_server/src_original
  common/                   # Tracked shared original Java additions (client + server)
  client/                   # Tracked client-only original Java additions
  server/                   # Tracked server-only original Java additions
  resources/{common,client,server}/  # Tracked custom non-Java assets
tools/
  PatchTool.java            # Cross-platform patch/overlay/lock/JAR/smoke-test utility
  ClientProbe.java          # Client JAR entrypoint & obfuscated classload verifier
scripts/                    # Automated setup, compile, reobf, build, patch, and verify scripts
docs/
  ID_REGISTRY.md            # Shared Block, Item, Packet, Entity, Window, and Config conventions
  ASSET_AUDIT.md            # Audit of beta_rewind-1.0.0.mrpack custom assets
  LAUNCHER_COMPATIBILITY.md # Prism Launcher & Beta 1.7.3 compatibility guide
```

All generated Mojang sources (`minecraft/`, `minecraft_server/`), downloaded JARs (`jars/`, `libraries/`), and built artifacts (`build/`) are `.gitignore`d and never committed to Git.

See [AGENTS.md](AGENTS.md) for the six-agent parallel development workflow.
