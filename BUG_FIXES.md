# Bug fixes and regression coverage

**Verified** means the dedicated automated probe for the behavior passed. **Manual** means the implementation is present and needs the indicated in-game or platform test. **Not applicable** and **Blocked** describe the Stage 1 checkout at commit `3e33864`.

## Rendering and UI

| Issue | Mapped client area | Check |
| --- | --- | --- |
| AMD depth-buffer precision | `Minecraft` display initialization | Manual. Compare coplanar scenes with the depth preference enabled and disabled. Query the actual depth bits with the OpenGL context active. Exercise fullscreen and windowed launch and the legacy-format fallback. |
| Far Lands rendering jitter | `EntityRenderer`, `RenderGlobal`, `WorldRenderer`, render lists and particles | Manual. Move along a Far Lands chunk boundary near ±12,550,824, looking at entities, weather, block selection and cracking. Compare generation with the baseline at the same seed. |
| Sleeping-camera rotation | `EntityRenderer` and render orientation | Manual. Sleep in beds facing all four directions and check scenery and billboards before waking. |
| Bow grip and mounted leggings | `RenderPlayer`, `RenderLiving` | Manual. Check bow alignment, helmet and carved pumpkin while walking and riding. Confirm standing leg pose returns after dismount. |
| First-person hand while riding | `ItemRenderer` | Manual. Mount a pig, boat and minecart with an empty hand and an item. Render from first and third person. |
| Container text, stacks and armor icons | `GuiContainer`, original inventory icons | Manual. Drag and hover stacks over labels. Check that foreground tooltips remain readable and empty-slot icons appear in the correct slots at each GUI scale. |
| Dropped-block scale | `RenderItem` | Manual. Drop cubes, slabs, fences, cactus, stairs and item stacks. Compare their relative scale. |
| Breaking animation viewed below | `RenderGlobal`, block renderer | Manual. Mine ceilings and partial-height blocks from below at close and far coordinates. |
| Death-screen score color | `GuiGameOver` | Manual. Die with a nonzero score and check the score uses Beta color formatting. |
| White or untextured hotbar | `GuiIngame`, rendering state | Manual. In fast graphics look at entities and compare the world and HUD, including Photo Mode. |
| Grass in inventory and dropped form | `RenderBlocks`, `RenderItem` | Manual. Compare side, top and bottom textures using the default pack and an existing custom pack. |
| Fence lighting | `RenderBlocks` | Manual. Place fences on opaque blocks, compare directly beneath the rail and post, and check all faces at day and night. |
| Torch undersides | `RenderBlocks` | Manual. Look up at upright and wall-mounted normal, lit-redstone and unlit-redstone torches. |
| Dragged video sliders | `GuiVideoSettings` | Run the UI probe for button retention. Repeat interactively in scaled and fullscreen windows. |
| Fullscreen cursor centering | `MouseHelper`, `Minecraft` | Manual. Open inventory while fullscreen, alt-tab, then repeat in a window at different GUI scales. |
| Achievement screen returned straight to gameplay | `GuiAchievements`, `GuiIngameMenu` | Manual. Open Achievements through the pause menu and use Done and Escape. Both should return to the pause screen. |
| Obsolete controller initialization and raw mouse | `Minecraft`, `MouseHelper`, `RewindRawMouse` | Manual. Compare keyboard, mouse buttons, wheel and relative movement with raw input enabled and disabled. Test losing and regaining focus. Working controller integration is absent from Stage 1. |

## Gameplay, tools and inventory

| Issue | Mapped area | Reproduction |
| --- | --- | --- |
| Excess lethal damage prevents slime splitting | `EntitySlime` on both sides | Kill a large slime with damage that leaves negative health and count the newly spawned small slimes. |
| Bed nightmares through walls | `SpawnerAnimals` on both sides | Put a bed in a closed structure. Test a sealed wall, an open entrance and an incomplete structure. |
| Boat dismount and fishing velocity | `Entity`, `EntityFish` on both sides | Dismount beside a shore block and in open water. Reel in a catch at short and long range and check that it travels toward the rod holder. |
| Saddled pig drops | `EntityPig` on both sides | Kill saddled and unsaddled pigs and count saddles independently of ordinary drops. |
| Fence collision and stair drops | `BlockFence`, `BlockStairs` on both sides | Walk into posts and connected rails from different sides. Harvest both wooden and cobblestone stairs and check item IDs. |
| Block-specific axe and pickaxe speed | `ItemAxe`, `ItemPickaxe`, `Block` on both sides | Compare hand, wrong tool, correct tool and Lapis versions on every listed wood and stone target. Keep tier requirements for ore. |
| Wooden slab harvest, fuel and malformed name metadata | `BlockStep`, `ItemSlab`, and furnace logic | Test single and double wood variants, stone variants, hand harvesting and invalid metadata. Compare the same furnace fuel stack before and after lighting. |
| Final tool durability and Silk Touch | singleplayer and server mining controllers | Compare final-durability and fresh versions of regular and Lapis tools. Verify the tool breaks and the expected block or resource is spawned once. |
| Source formation above water and unsupported lava drainage | `BlockFlowing` on both sides | Form a water source above water with two horizontal sources. Remove lava's only source and run queued updates until the exposed flow drains. Test a second connected source. |
| Blocks broken by liquid lose drops | `BlockFlowing` on both sides | Let each liquid flow into fragile blocks on an ordinary authoritative world and count resulting drops. |
| Lava-bucket fuel return | `TileEntityFurnace` on both sides | Smelt with a lava bucket, retrieve the empty bucket, and verify one fuel item was consumed. |
| State and metadata in pick block | `RewindPickBlock`, `Minecraft` | Pick active and inactive variants, slab and wool metadata, and available survival inventory stacks. Check that a missing item creates no stack. |

## Networking, save and packaging

| Issue | Mapped area | Reproduction |
| --- | --- | --- |
| TCP buffering and artificial packet sleeps | `NetworkManager` and client/server connection entrypoints | Compare loopback request/reply and ordered chat. Toggle Nagle behavior before connecting and check socket state. Repeat idle, on disconnect and with chunk data queued. |
| Multiplayer entity interpolation | client remote entity update paths | Observe players, mobs, occupied and empty boats, and minecarts from a second client over both normal and artificially delayed connections. Check movement, rotation and collision. |
| Multiplayer mining delay | `PlayerControllerMP` and server item manager | Mine consecutive matched blocks while holding the button. Verify cancel, retarget and tool changes using the server world as the authority. |
| Failed tile entity discards the chunk | chunk loaders and original recovery helper | Load and re-save a chunk with valid terrain, one valid tile and one invalid tile. Verify isolation and recovered NBT after another load. Also exercise a malformed tag with readable coordinates. |
| Configurable autosave | client world, dedicated server settings and world loop | Check the 30-second default, a changed interval, paused local worlds and shutdown. Observe save scheduling after changing the client setting. |
| Windows thread scheduling | original `GameThreadScheduling`, native bridge and `Minecraft.run` | Build checks require native x86, x86-64 and ARM64 PE libraries only in the client. Runtime MMCSS registration and cleanup require Windows and are covered by the procedure in [PERFORMANCE.md](PERFORMANCE.md). |

## Underlying causes

The original display construction did not request 24-bit depth. Rendering also converted large absolute positions to floats before subtracting the camera and could use a different transform for the damage overlay than the chunk display list. The revised renderer requests greater depth precision and subtracts camera and chunk origins before narrowing to float. It leaves terrain generation and world coordinates in their original format.

Sleeping view and billboard orientation used a yaw that could diverge from the occupied bed. The new view derives the orientation from the actual bed. Armor render passes used separate model instances whose riding state was stale. The render pass now propagates that state and the first-person arm uses its own pose. Held bows are positioned from the grip. Inventory and dropped block rendering now select face textures and scales appropriate to the block. Fence rails no longer sample the opaque block beneath their elevated lower face. Torch meshes include their previously missing lower cap.

The HUD depended on texture and blending state left by world rendering. The HUD now establishes the state it needs. The inventory renders static foreground labels before stacks and uses an original icon atlas when an armor slot is empty. The video screen no longer replaces the active slider on mouse-down. Fullscreen mouse release uses current display dimensions. The input hook selects relative JInput motion on supported systems and falls back to the existing LWJGL path.

The slime split branch tested for exactly zero health. The nightmare code accepted a nearby partial path without confirming the sleeper could be reached from its end. Boat exits used the mount's elevation without checking terrain clearance. The fishing velocity grew with distance. Both game sides now accept lethal slime overkill, check the bed approach, choose a collision-safe dismount position, and bound the catch's launch speed.

The mining allowlists were missing block IDs, and wooden slabs shared a rock material and harvest logic with stone slabs. The final-durability path checked tools after damage had removed the stack. The existing controllers now use slab metadata, preserve ore tiers, and snapshot the active tool's harvest and Silk Touch decision before applying wear. Stairs delegate several properties to their model block, so they now explicitly drop their own item. Furnace fuel consumption left no empty bucket for lava and did not distinguish slab materials. It now uses the container item and checks slab metadata. Inventory name lookup guards invalid slab values.

Water source formation checked the current block's metadata instead of its support. Slow lava recession could exit without scheduling another tick, and removed flow could still propagate that tick. The vertical displacement path bypassed the normal flow/drop handler. Both versions now use the supporting water metadata, reschedule held lava, stop removed flows, and perform vertical displacement through the same existing path as horizontal flow.

## Public release changelog review

| Additional entry or family | Applicability |
| --- | --- |
| Wrinkles in bow, stairs, armor-slot, saddle, torches, water/lava, wood slabs, viewport state, last durability, multiplayer mining and save changes | Covered by the matching regression rows above. |
| FPS limiter UI, render-distance sliders, brightness and fog sliders, FOV sliders, panorama and front-view feature interactions | Not applicable. Stage 1 lacks those optional slider or panorama implementations. Original fullscreen and GUI-scale paths remain in scope. |
| High-DPI viewport and screenshot readback, smooth camera and third-person wall crossing | Implemented in the existing camera and viewport paths. Test a 2× scale display and resized windows, smooth camera across focus and FPS changes, and third-person camera against walls. |
| Optional third-person setting hid the crosshair | Already resolved in the Stage 1 HUD shared across its two camera views. Photo Mode deliberately hides the HUD. |
| Invalid recipe entries, non-wood slab fuels, double wood slab speed | Implemented in the existing crafting, furnace and mining paths. Included in the mapped gameplay probes. |
| Resource-URL length and proxy defaults | Not applicable. Stage 1 has no configurable resource URL. |
| Extended Photo Mode, vanilla controls and keybinds | Implemented guards against unbound key actions and inappropriate actions while an input screen is open. Verify the bound screenshot and HUD-hide keys, conflict indications, clearing bindings, and fullscreen transitions. Optional isometric panning and front-view interactions do not apply. |
| StationAPI, Apron, Babric/Fabric mod loading, Mod Menu, third-party mod compatibility, config migrations and optional tweak crashes | Not applicable to the standalone fork. |
| Optional recipes, block placement changes, alternate drops, terrain and historic mechanics, sounds, and tweaks the changelog later corrected | Not applicable where the associated optional feature is absent. The shared correctness cases for existing furnace, collision and inventory behavior remain in scope. |

Stage 1 lacks the later controller implementation, Creative and Spectator modes and their switcher, command suggestions, and shader packs. Their integration checks are **blocked** pending the corresponding standalone Rewind changes. Existing Stage 1 gameplay remains covered by the original gameplay probe.

## Verification results

| Status | Coverage |
| --- | --- |
| Implemented and verified | Both clean RetroMCP builds, Java 8 bytecode and JAR structure, Prism entrypoint classloading, dedicated server boot/shutdown, original Stage 1 feature probes, slimes and saddle drops, test fixtures for bed approaches and boat dismounts, fishing, fence geometry, stairs, fluid propagation and downward water displacement, tool effectiveness/slabs/fuel/recipes, last-use drops and Silk Touch on both authority paths, pick-block metadata, video slider widget retention, configuration round-trip, idle TCP loopback, and corrupt block-entity recovery through two NBT round trips. |
| Implemented, awaiting in-game or platform verification | AMD depth precision, Far Lands visual stability, remaining graphical rows, physical mouse and fullscreen behavior, live multiplayer interpolation and consecutive mining, macOS client runtime, Windows MMCSS registration/reversion, and full existing-world playthroughs. |
| Already resolved | Shared HUD crosshair for the existing first- and third-person views. |
| Not applicable | Optional front view, panorama and slider extensions absent from Stage 1, mod-loader compatibility reports, and optional recipes/terrain/restored mechanics outside the correctness update. |
| Blocked | Integration tests against a working controller, Creative/Spectator mode switching, command suggestions and shader packs require the corresponding standalone Rewind implementation. Complete GitHub Actions artifact upload requires a private repository. |

Full replacement JAR locations are `build/minecraft.jar` and `build/minecraft_server.jar`. A private manual workflow run places both in `rewind-beta-replacement-jars` under the run's **Artifacts** section.
