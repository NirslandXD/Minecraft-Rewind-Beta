# Modrinth `.mrpack` Asset & Content Audit (`beta_rewind-1.0.0.mrpack`)

This document summarizes the inspection of `beta_rewind-1.0.0.mrpack` ("Beta Rewind" v1.0.0, a Minecraft 1.20.1 Fabric modpack targeting classic Beta style) and how its custom assets map to a native Minecraft Beta 1.7.3 RetroMCP-Java codebase.

> **Important**: `beta_rewind-1.0.0.mrpack` and any extracted proprietary Mojang assets are kept **out of Git** (`.gitignore`). This document records the baseline audit. See [the stage 1 report](STAGE1.md) for the sprites currently mapped into the client.

---

## 1. Custom Original Assets Identified in `.mrpack`

### A. KubeJS Custom Block & Item Textures (Original Pack Additions)
Located in `overrides/kubejs/assets/kubejs/` (and duplicated in `overrides/addons/Rewind Content Pack Vol. 1/kubejs/assets/kubejs/`):
- **Cyan Rose block texture**: `textures/block/cyan_rose.png` (237 bytes)
  - Accompanied by 1.20.1 definitions (`blockstates/cyan_rose.json`, `models/block/cyan_rose.json`, `models/item/cyan_rose.json`) and `startup_scripts/cyan_rose.js` / `server_scripts/cyan_rose_generation.js`.
- **Lapis Lazuli tool textures**:
  - `textures/item/lapis_pickaxe.png` (294 bytes)
  - `textures/item/lapis_axe.png` (276 bytes)
  - `textures/item/lapis_shovel.png` (267 bytes)
  - `textures/item/lapis_hoe.png` (262 bytes)
  - Defined in `startup_scripts/lapis_tools.js` (durability `179`, mining speed `4.75`, harvest level `2`, damage bonuses, repair material `lapis_lazuli`) and `server_scripts/lapis_tools.js` (Silk Touch harvest behavior).

### B. KubeJS Custom Texture & Language Overrides (`overrides/kubejs/assets/minecraft/`)
- **Wool overrides** (2 textures): `textures/block/light_blue_wool.png` (742 bytes), `textures/block/orange_wool.png` (720 bytes).
- **Dye / pigment item overrides** (18 textures): `black_dye.png`, `blue_dye.png`, `bone_meal.png`, `brown_dye.png`, `cocoa_beans.png`, `cyan_dye.png`, `gray_dye.png`, `green_dye.png`, `ink_sac.png`, `lapis_lazuli.png`, `light_blue_dye.png`, `light_gray_dye.png`, `lime_dye.png`, `magenta_dye.png`, `orange_dye.png`, `pink_dye.png`, `purple_dye.png`, `red_dye.png`, `white_dye.png`, `yellow_dye.png`.
- **Language overrides** (`assets/minecraft/lang/en_us.json`):
  - Renames dye variants to clarify dye usage (`Lapis Lazuli [Dye]`, `Ink Sac [Dye]`, `Cocoa Beans [Dye]`, `Bone Meal [Dye]`). Note: Beta 1.7.3 natively uses `ItemDye` metadata on a single dye item (`dyePowder`), not separate dye items, and uses `lang/en_US.lang`.

### C. FancyMenu UI Assets (`overrides/config/fancymenu/assets/`)
- `airbutton.png` (151 bytes)
- `minecraft.png` (3,442 bytes)
- `panorama_overlay.png` (31,489 bytes)

---

## 2. Packaged Resource Packs (`overrides/config/paxi/resourcepacks/`)

Inspection of `overrides/config/paxi/resourcepacks/` shows six bundled packs primarily used to backport Beta-era textures, sounds, and UI strings into 1.20.1:
1. **`Beta Textures`**:
   - Contains 67 block textures, 43 item textures, 37 entity textures, 27 GUI textures, 41 particle textures, 20 armor model textures, 2 colormaps (`foliage.png`, `grass.png`), 1 environment texture (`moon_phases.png`), 1 font texture, retro `.ogg` sound effects (`ambient/`, `block/`, `damage/`, `fire/`, `liquid/`, `mob/`, `random/`, `step/`, `shm/`), `en_us.json` (Beta-style loading strings such as `"Generating level"`, `"Loading level"`, `"Simulating world for a bit"`, `"Save and quit to title"`), and OptiFine/shader overrides for 1.20.1.
   - Note: Most textures and sounds in `Beta Textures` are 1.20.1-format copies of Beta 1.7.3's native assets (which Beta 1.7.3 already ships in `jars/minecraft.jar` and `jars/assets/`), except specific custom/UI additions (e.g., `sounds/shm/*.ogg`, `gui/` tweaks) that must be checked individually before any inclusion.
2. **`OldFoodTextures`**:
   - 35 retro 16x16 food sprites (only relevant for foods that exist in Beta 1.7.3 or are intentionally backported).
3. **`ProgrammerArt`**:
   - Standard 1.13/Programmer Art fallback pack for 1.20.1.
4. **`Music Revised`**:
   - `sounds.json` restricting menu/game music to classic C418 Beta-era tracks (`calm1..3`, `hal1..4`, `nuance1..2`, `piano1..3`, `menu1..4`). Beta 1.7.3 already uses only these classic tracks via `jars/assets/indexes/b1.7.json`.
5. **`CreativeTabs`** & **`Controlify Virtual Keyboard Fix`**:
   - 1.20.1 mod-specific JSON/GLSL assets (not applicable to Beta 1.7.3).

---

## 3. Gameplay & Content Reference Inside `.mrpack` (For Future Feature Agents)

When feature development begins later, the `.mrpack` also provides reference specs in `overrides/kubejs/` and `overrides/config/paxi/datapacks/`:
- `cyan_rose`: Small flower block (`cyan_rose.png`), yields 2x cyan dye, spawns in flower patches.
- `lapis_tools`: Lapis Lazuli pickaxe/axe/shovel/hoe with Silk Touch mining behavior, 179 uses, 4.75 speed, iron harvest level.
- `custom_recipes`: Crying obsidian & red nether bricks recipes (if those blocks are later added).
- `slime_stuff` / `food_stack_sizes` / `hungertopoison` / `nirslands_modpack_utilities.json`: Beta-style food stacking, slime spawning rules, and UI adjustments.

---

## 4. Beta 1.7.3 Integration Rules

1. **Sprite Atlases vs. Separate PNGs**:
   - Vanilla Beta 1.7.3 reads block sprites from `terrain.png` and item sprites from `gui/items.png` (`256x256`, 16x16 tiles, indices `0..255`), not `assets/<ns>/textures/{block,item}/*.png`.
   - Future client rendering work must either:
     - Implement a custom texture/atlas extension hook (recommended to avoid binary merge conflicts on `terrain.png` and `gui/items.png`), OR
     - Stitch custom 16x16 tiles into `src/resources/client/terrain.png` and `src/resources/client/gui/items.png` at explicitly reserved indices in `docs/ID_REGISTRY.md`.
2. **Language Files**:
   - Beta 1.7.3 uses `lang/en_US.lang` (`tile.<key>.name=...`, `item.<key>.name=...`), not JSON.
3. **Copyright Hygiene**:
   - Do **not** commit extracted Mojang textures or sounds into `src/resources/` in Git. Only track original custom artwork/assets (e.g., `cyan_rose.png`, `lapis_*.png`, original UI/audio files) or clean programmatic texture-patching scripts if needed later.
