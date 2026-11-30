# AGENTS.md — Shared Instructions for Six Parallel Development Agents

This repository builds a custom **Minecraft Beta 1.7.3** client and dedicated server using **RetroMCP-Java v1.2** (`b1.7.3`), generating complete replacement JARs for personal use in Prism Launcher.

> **Hard Constraints**:
> - **Use RetroMCP-Java v1.2 only** — NEVER introduce Fabric, Forge, Babric, StationAPI, ModLoader, or Mixin dependencies.
> - **Do NOT commit proprietary Mojang code, assets, or JARs** (`minecraft/`, `minecraft_server/`, `jars/`, `libraries/`, `conf/`, `build/`, `*.jar`, `*.zip`, `*.mrpack`).
> - **All agents MUST use the exact same RetroMCP version (`v1.2`) and `b1.7.3` mappings** pinned in `config/retromcp-lock.json` and `config/b1.7.3/`.

---

## 1. Environment Reconstruction (Codex Cloud & Local)

### Codex Cloud Setup Script
Configure Codex Cloud environment setup to run:
```bash
./scripts/setup.sh
```
On Windows PowerShell:
```powershell
.\scripts\setup.ps1
```

What `setup` does automatically:
1. Acquires & SHA-256-verifies `RetroMCP-Java-CLI.jar` (`v1.2`).
2. Uses Python 3.8 or newer to stage checksum-pinned inputs. The RetroMCP wrapper syncs `options.cfg` from `config/options.cfg.template`.
3. Stages the checked-in mappings and downloads the original client and server JARs and build libraries. Checks all files against the hashes in `config/retromcp-lock.json` and the pinned version metadata.
4. Runs `RetroMCP-Java-CLI.jar decompile -source=8 -target=8 -javacargs=-Xlint:-options` to generate separate client (`minecraft/`) and server (`minecraft_server/`) workspaces.
5. Reconstructs working sources by running `apply-patches` (`src_original` + `src/patches/{client,server}` + `src/{common,client,server}` + `src/resources/*` -> `src`).

---

## 2. Repository Directory Architecture

### Tracked in Git (Permitted Code, Patches, Config, Tooling)
- `config/` — Pinned `retromcp-lock.json`, `options.cfg.template`, and non-proprietary `b1.7.3/` mappings/exceptions/version metadata.
- `src/patches/client/` — Per-file unified diffs against `minecraft/src_original/` (e.g. `src/patches/client/net/minecraft/src/Block.java.patch`).
- `src/patches/server/` — Per-file unified diffs against `minecraft_server/src_original/`.
- `src/common/` — Original shared Java classes (overlayed into **both** client and server). Must compile in both environments (no `org.lwjgl.*`, no `net.minecraft.client.*`, no `net.minecraft.server.*`, no client-only `Render*`/`Gui*` classes!).
- `src/client/` — Original client-only Java additions (overlayed into `minecraft/src/`).
- `src/server/` — Original server-only Java additions (overlayed into `minecraft_server/src/`).
- `src/resources/common/`, `src/resources/client/`, `src/resources/server/` — Original non-Java resources (textures, lang additions, sounds) compiled/packed into the replacement JARs.
- `tools/` & `scripts/` — Build, patch, reobfuscation, and verification automation.
- `docs/` — Shared `ID_REGISTRY.md`, `ASSET_AUDIT.md`, and `LAUNCHER_COMPATIBILITY.md`.

### Ignored / Generated (NEVER Commit!)
- `minecraft/` — Decompiled & patched **Client** workspace (`src_original/`, `src/`, `bin/`, `reobf/`, `jars/`, `md5/`, `game/`).
- `minecraft_server/` — Decompiled & patched **Server** workspace (`src_original/`, `src/`, `bin/`, `reobf/`, `jars/`, `md5/`, `game/`).
- `jars/`, `libraries/`, `conf/`, `patches/`, `build/`, `options.cfg`, `RetroMCP-Java-CLI.jar`.

---

## 3. Daily Developer & Agent Workflow

### Making Code Changes
1. **Prefer original classes over editing Mojang files**:
   - Put shared new logic in `src/common/net/minecraft/rewind/...` (or `src/common/net/minecraft/src/...`).
   - Put client-only original classes in `src/client/...` and server-only original classes in `src/server/...`.
   - Keep hooks in existing Mojang classes (`minecraft/src/...` and `minecraft_server/src/...`) as minimal 1–5 line callouts whenever possible!
2. **Syncing original additions into the RetroMCP workspace**:
   - After creating/editing files in `src/{common,client,server}` or `src/resources/*`, run `./scripts/apply-patches.sh` (or `.\scripts\apply-patches.ps1`) — wait: **export your Mojang patches first** (`export-patches`) if you already have uncommitted edits inside `minecraft/src` or `minecraft_server/src`, because `apply-patches` resets `src` cleanly from `src_original` before re-applying patches and overlays!
3. **Exporting edits to Mojang files into Git**:
   - Edit the file inside `minecraft/src/...` and/or `minecraft_server/src/...`.
   - Run `./scripts/export-patches.sh` (or `.\scripts\export-patches.ps1`) to regenerate clean LF per-file diffs in `src/patches/client/` and `src/patches/server/`.
   - Never manually hand-edit `.patch` headers when `export-patches` can generate them cleanly.
4. **Compiling, Reobfuscating, and Full Build**:
   - Compile only: `./scripts/compile.sh [all|client|server]`
   - Reobfuscate only: `./scripts/reobf.sh [all|client|server]`
   - Full build (recompile + reobf + complete replacement JARs + JAR verification): `./scripts/build.sh` (or `--apply-patches` for clean patch-to-JAR build)
   - Client full builds require Zig 0.15.2 on PATH or its location in `REWIND_ZIG`.
   - Full verification suite (lock check, JAR structure, Java 8 bytecode check, `ClientProbe`, patch round-trip, headless server boot smoke test): `./scripts/verify.sh`

> **CRITICAL RETRO-MCP DETAIL**: `RetroMCP-Java-CLI.jar` returns exit code `0` even when `javac` fails! **Always** invoke RetroMCP through `scripts/compile.*`, `scripts/reobf.*`, or `scripts/build.*` — our wrappers parse RetroMCP logs, check compiled `.class` outputs, and fail non-zero on any error.

---

## 4. Parallel Coordination Rules for Six Agents

Assign agents to distinct feature domains and strictly respect boundaries to prevent merge conflicts:

| Agent | Assigned ID Ranges (see `docs/ID_REGISTRY.md`) | Recommended Focus Boundary |
| --- | --- | --- |
| **Agent 1** | Blocks `112..135`, Items `200..299`, Packets `210..217`, Entities `64..69`, Windows `10..19` | Blocks, Worldgen, Foliage/Flowers |
| **Agent 2** | Blocks `136..159`, Items `300..399`, Packets `218..225`, Entities `70..75`, Windows `20..29` | Tools, Gear, Mining & Recipes |
| **Agent 3** | Blocks `160..183`, Items `400..499`, Packets `226..233`, Entities `76..81`, Windows `30..39` | Mobs, AI, Spawning & Combat |
| **Agent 4** | Blocks `184..207`, Items `500..599`, Packets `234..241`, Entities `82..89`, Windows `40..49` | Food, Survival Mechanics, Player State |
| **Agent 5** | Blocks `208..231`, Items `600..699`, Packets `242..249`, Entities `96..103`, Windows `50..59` | Client GUI, Rendering, Menus, Audio/Assets |
| **Agent 6** | Blocks `232..255`, Items `700..799`, Packets `250..254`, Entities `104..111`, Windows `60..69` | Dedicated Server Commands, Networking, Config/Admin |

### Conflict-Avoidance Rules
1. **Per-File Patches Only**: `export-patches` creates one `.patch` per modified Mojang `.java` file. Avoid editing central registry files (`Block.java`, `Item.java`, `Packet.java`, `CraftingManager.java`) unnecessarily; when you must register items/blocks/packets/recipes, prefer a single-line bootstrap callout (e.g., `RewindAgentXRegistry.init();`) or clean modular hook so merges are trivial.
2. **Update `docs/ID_REGISTRY.md`**: Every PR that claims a Block ID, Item ID, Packet ID, Entity ID, Window ID, or Config key **must** record the exact allocation in `docs/ID_REGISTRY.md`.
3. **Separate Client & Server Awareness**:
   - Remember client and server have **different** decompiled codebases and some differing obfuscated/MCP names (for example, `Block.java` and `Item.java` exist in both, while `EntityPlayerSP` / `Render*` / `Gui*` exist only on client, and `EntityPlayerMP` / `ServerConfigurationManager` exist only on server).
   - Never reference `net.minecraft.client.*` or `org.lwjgl.*` from `src/common/` or `src/server/`.
   - Keep `Packet` IDs and `readPacketData`/`writePacketData` wire layouts identical between client and server.
4. **Java 8 Source & Bytecode Constraint**:
   - All Java code must compile cleanly with `--release 8` (Java 8 syntax and standard library only — no `var`, `List.of`, `switch` expressions, text blocks, or Java 9+ APIs).
   - Verify with `scripts/verify.sh` / `scripts/verify.ps1` that every `.class` in `build/*.jar` has major version `<= 52`.
5. **`World.java` Fernflower Non-Determinism Note**:
   - Fernflower occasionally flips the branch condition in `World.scheduleLightingUpdate` (`lightingUpdatesScheduled == 50` vs `!= 50`, around client line `1679` / server line `1434`) across fresh decompiles. Do **not** modify lines around `scheduleLightingUpdate` unless specifically fixing lighting; keep `World.java` patches tightly scoped to the exact lines you need.
6. **Binary Texture Atlas Discipline**:
   - Do not modify `terrain.png` or `gui/items.png` in parallel across multiple agents (binary files cannot auto-merge). Check `docs/ASSET_AUDIT.md` and `docs/ID_REGISTRY.md` before adding custom sprites.

---

## 5. Pre-Merge Verification Checklist (Mandatory for Every Agent)

Before finishing any task or opening a PR:
1. Run `export-patches` so all Mojang edits are captured in `src/patches/{client,server}` and all original files are tracked in `src/{common,client,server,resources}`.
2. Run clean reconstruction + build:
   - Linux/Codex Cloud: `./scripts/build.sh --apply-patches`
   - Windows: `.\scripts\build.ps1 -ApplyPatches`
3. Run full verification:
   - Linux/Codex Cloud: `./scripts/verify.sh`
   - Windows: `.\scripts\verify.ps1`
4. Run `git status` and confirm **zero** proprietary decompiled `.java` files (`minecraft/`, `minecraft_server/`) or `.jar` files (`jars/`, `build/`, `libraries/`) are staged or untracked.
