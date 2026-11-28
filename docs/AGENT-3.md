# Agent 3 game modes, chat and commands

Based on Phase 0 commit `e5a0f9e90491fe2dc30562b3486106541ba88e63`. The branch builds a client mod for the original Beta 1.7.3 game with the existing Babric, Barn and Java 8 toolchain.

## Behaviour

- Existing worlds without the mode tag open in Survival. Local worlds save Creative or Spectator in the `RewindGameMode` integer in the world's `Data` compound. IDs are Survival 0, Creative 1 and Spectator 3. Unknown values fall back to Survival. Setting Survival omits the extra tag on the next save. Player inventory uses the existing Beta inventory storage in every mode.
- Creative uses the inventory binding for its catalogue. Select a category or type a name or numeric ID to search. Left click loads a full stack, and right click loads one item into the active hotbar slot. Middle click selects a matching hotbar slot or creates one item in the active slot. Use the original movement keys and double-tap the jump binding to toggle flight. Jump and sneak move vertically.
- Spectator flies through solid blocks. The mouse wheel adjusts flight speed. Left-click a living entity to use its view and press sneak to leave. Fly freely to move after leaving. Switching to another mode inside solid blocks attempts to move the player clear of the obstruction.
- Hold F3 and press F4 to open the mode switcher. Use F4 or click to select. Release F3 to apply or press Escape to cancel.
- Chat opens with the existing chat binding or slash. Use the wheel or Page Up and Page Down for received chat, Up and Down for sent history, and Ctrl+Up and Ctrl+Down to browse history when the suggestion list has focus. Tab inserts the highlighted suggestion. Shift selects text. Ctrl or Command supports select all, cut, copy and paste as well as word navigation.
- In a local world, use `/help` for registered commands. The local owner has permission level 2. Command identifiers come from the Beta registries. `/setblock` and `/fill` accept a block ID with optional `:data`. The fill limit is 32,768 blocks. Entity spectating uses the existing camera through living entities. No imported art or new dependencies are included. See the [Phase 0 pack audit](ASSETS.md) for the inspected manifest, override and licensing details.

## Integration

| Owner | Contract |
| --- | --- |
| Agent 1 and integrator | Provide the mapped dedicated-server build and negotiated client/server transport. The server owns per-player saved mode, permission checks, authoritative movement, inventory and editing, and spectator visibility. It must expose authoritative mode and permission changes on join, respawn, world change and administrative updates. |
| Agent 1 and integrator | Use `CommandTree.Source` for permission-filtered command execution and argument candidates. Route owned commands through `CommandTree` and fall back to the Beta command handler for legacy commands. Correlate suggestions with input, cursor and request identity. Send only permitted commands and candidates. Plain chat and legacy slash commands already use Beta's existing chat path in remote worlds. |
| Agent 4 | The screens are `modes.CreativeScreen`, `modes.ModeSwitcher`, and `modes.RewindChatScreen`. Keep UI component changes compatible with Beta's `Screen` focus, pause and keyboard-repeat lifecycle. Coordinate `InGameHud.render` before modifying chat rendering. |
| Agent 5 | The mode switcher uses the F3/F4 chord. Flight uses the existing jump and sneak actions. Mouse-wheel actions are routed to Spectator speed or the active scrollable screen. Route controller equivalents through the same actions if controller input wraps the physical event loop. |
| Gameplay and integrator | `LocalModes.mode` exposes local capability state. Keep the `RewindGameMode` tag and IDs above in the registry allocation record. Phase 0 has no custom packet allocations, and this branch makes none. |

### Hook points and merge risks

Mapped names use Barn b1.7.3+build.8. The [Mixin configuration](../src/main/resources/rewind.mixins.json) contains the registrations needed to build this branch independently. Reconcile it with other feature branches at integration.

| Target and descriptor | Injection |
| --- | --- |
| `Minecraft.tick()V` | Redirect calls to `ClientPlayerEntity.method_136(IZ)V`, `PlayerInventory.method_692(I)V`, the chat-opening `Minecraft.isWorldRemote()Z`, and inventory/chat `Minecraft.setScreen(Lnet/minecraft/client/gui/screen/Screen;)V` calls. Coordinate with Agent 5 on input ownership. |
| `Minecraft.method_2107(I)V`, `method_2110(IZ)V`, `method_2103()V` | Cancellable entry for Spectator and Creative input. Redirect the single `InteractionManager.method_1707(IIII)V` call to handle Creative break on press. |
| `WorldProperties.<init>(Lnet/minecraft/nbt/NbtCompound;)V`, `<init>(Lnet/minecraft/world/WorldProperties;)V`, `updateProperties(Lnet/minecraft/nbt/NbtCompound;Lnet/minecraft/nbt/NbtCompound;)V` | Read, copy and write mode at return. |
| `ClientPlayerEntity.method_910()V`, `move(DDD)V`, `method_1372(DDD)Z` | Update flight after vanilla reads input. Override movement and solid-block push for the relevant modes at entry. |
| `PlayerEntity.damage(Lnet/minecraft/entity/Entity;I)Z`, `dropSelectedItem()V`, `method_520(Lnet/minecraft/entity/Entity;)V` | Cancellable entry for damage, drops and contact. |
| `PlayerInventory.method_671(Lnet/minecraft/item/ItemStack;)Z`, `ItemStack.damage(ILnet/minecraft/entity/Entity;)V` | Cancellable entry for collection and durability. |
| `InteractionManager.method_1712(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;Lnet/minecraft/item/ItemStack;)Z`, `method_1713(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;Lnet/minecraft/item/ItemStack;IIII)Z` | Creative item-use snapshot at entry and snapshot around `ItemStack.method_701(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/world/World;IIII)Z`. |
| `World.method_149(DDDD)Lnet/minecraft/entity/player/PlayerEntity;`, `MobEntity.method_910()V`, `class_457.method_1512(Lnet/minecraft/world/World;III)V` | Exclude Spectator from proximity targeting, existing mob targets and pressure-plate detection. |
| `InGameHud.render(FZII)V`, `addChatMessage(Ljava/lang/String;)V` | Redirect the count of visible chat messages while the custom chat screen is open. Increase the retention constant to 500. |
| `class_555.method_1845(FI)V`, `PlayerEntityRenderer.render(Lnet/minecraft/entity/player/PlayerEntity;DDDFF)V` | Skip the first-person hand pass and player-model render for Spectator. Coordinate renderer hooks with Agent 6. |

## Verification and limitations

Run `python3 scripts/rewind.py setup`, `python3 scripts/rewind.py build`, and `python3 -m unittest discover -s tests -v`. The added runtime test starts Babric with the original Beta JAR and loads the production mod. It exercises NBT round trips, remote permission gating, local commands and suggestions, player flight, damage, pickup, camera changes, inventory retention, catalogue selection and chat completion insertion. It runs headless. The existing software OpenGL workflow tests a title-screen frame and should be supplemented with in-world UI testing.

Dedicated-server mode execution, server command suggestions, permission synchronization, per-player save state and client/server spectator visibility depend on the server and transport contracts above. The catalogue uses active-slot selection and Beta item metadata. The local command grammar lacks entity selectors, NBT arguments and modern command variants. Keyboard, mouse and clipboard behaviour requires graphical verification. World save tests cover Beta level.dat for a new world and for a legacy-format fixture.

## Changelog

- Added singleplayer mode persistence, Creative catalogue and gameplay, and Spectator movement and entity views.
- Added the F3/F4 switcher and local command execution, suggestions and syntax preview.
- Added the chat editor, sent and received history, text selection and clipboard actions.
- Added headless Beta runtime tests and documented shared integration points.
