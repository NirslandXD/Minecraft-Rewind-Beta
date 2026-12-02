# Shared ID Registry & Configuration Conventions (Minecraft Beta 1.7.3)

All six parallel development agents **must** allocate new IDs strictly within their assigned non-overlapping ranges and record concrete allocations in this table in the same PR that introduces them. Client and dedicated server registrations **must match identically** for every Block, Item, Packet, Entity, TileEntity, and GUI Window ID.

---

## 1. Block IDs (`Block.blocksList[256]`)

In Beta 1.7.3, chunk block arrays are 8-bit (`0..255`). Vanilla occupies `0..96` (`0` = air, `1..96` = vanilla blocks `stone` through `trapdoor`, with `Block.cloth` = `35`).

| Range | Owner | Status / Notes |
| --- | --- | --- |
| `0` | Vanilla | Air (`null`) |
| `1..96` | Vanilla (`Block.java`) | Occupied (`1` stone .. `96` trapdoor) |
| `97..111` | **Core / Shared** | Reserved for shared pack-wide foundational blocks (15 slots) |
| `112..135` | **Agent 1** | 24 block IDs |
| `136..159` | **Agent 2** | 24 block IDs |
| `160..183` | **Agent 3** | 24 block IDs |
| `184..207` | **Agent 4** | 24 block IDs |
| `208..231` | **Agent 5** | 24 block IDs |
| `232..255` | **Agent 6** | 24 block IDs |

### Allocated Block IDs
| ID | Constant / Class | Owner | Notes |
| --- | --- | --- | --- |
| 112 | `Block.rewindCyanRose` | Blocks | Terrain atlas slot 256 |
| 113 | `Block.rewindCoalBlock` | Blocks | Terrain atlas slot 257 |
| 114 | `Block.rewindRedstoneBlock` | Blocks | Terrain atlas slot 258 |
| 115 | `Block.rewindCryingObsidian` | Blocks | Terrain atlas slot 259 |
| 116 | `Block.rewindSlimeBlock` | Blocks | Terrain atlas slot 260 |

---

## 2. Item IDs (`Item.itemsList[32000]`)

In Beta 1.7.3, `new Item(rawId)` sets `shiftedIndex = 256 + rawId`. Slots `0..255` in `Item.itemsList` are reserved for `ItemBlock` instances corresponding to Block IDs `0..255`. Vanilla items occupy `rawId` `0..103` (`shiftedIndex` `256..359`) and `2000..2001` (`shiftedIndex` `2256..2257`, `record13` and `recordCat`).

| Raw ID (`Item(id)`) | `shiftedIndex` (`256 + id`) | Owner | Notes |
| --- | --- | --- | --- |
| `0..103` | `256..359` | Vanilla (`Item.java`) | Occupied (`shovelSteel` .. `shears`) |
| `104..199` | `360..455` | **Core / Shared** | 96 item IDs |
| `200..299` | `456..555` | **Agent 1** | 100 item IDs |
| `300..399` | `556..655` | **Agent 2** | 100 item IDs |
| `400..499` | `656..755` | **Agent 3** | 100 item IDs |
| `500..599` | `756..855` | **Agent 4** | 100 item IDs |
| `600..699` | `856..955` | **Agent 5** | 100 item IDs |
| `700..799` | `956..1055` | **Agent 6** | 100 item IDs |
| `800..1999` | `1056..2255` | **Reserve** | Unassigned overflow pool (requires coordinator PR) |
| `2000..2001` | `2256..2257` | Vanilla (`Item.java`) | Occupied (`record13`, `recordCat`) |
| `2002..2099` | `2258..2355` | **Music Discs / Audio** | Reserved for custom records (coordinate in PR) |

### Allocated Item IDs
| Raw ID | `shiftedIndex` | Constant / Class | Owner | Notes |
| --- | --- | --- | --- | --- |
| 300 | 556 | Retired Lapis Sword ID | Reserved | Old saved stacks convert to Iron Swords |
| 301 | 557 | `Item.rewindLapisPickaxe` | Tools | Item atlas slot 258 |
| 302 | 558 | `Item.rewindLapisAxe` | Tools | Item atlas slot 259 |
| 303 | 559 | `Item.rewindLapisShovel` | Tools | Item atlas slot 260 |
| 304 | 560 | `Item.rewindLapisHoe` | Tools | Item atlas slot 261 |
| 500 | 756 | `Item.rewindRottenFlesh` | Food | Item atlas slot 256 |

---

## 3. Packet IDs (`Packet.java`, `0..255`)

In Beta 1.7.3, packet IDs are unsigned bytes (`0..255`) registered via `Packet.addIdClassMapping(id, clientBound, serverBound, clazz)` in **both** `minecraft/src/net/minecraft/src/Packet.java` and `minecraft_server/src/net/minecraft/src/Packet.java`. Both sides must register identical IDs, directions, and wire serialization formats.

### Vanilla Beta 1.7.3 Occupied Packet IDs
- `0..25`: `0` KeepAlive, `1` Login, `2` Handshake, `3` Chat, `4` UpdateTime, `5` PlayerInventory, `6` SpawnPosition, `7` UseEntity, `8` UpdateHealth, `9` Respawn, `10` Flying, `11` PlayerPosition, `12` PlayerLook, `13` PlayerLookMove, `14` BlockDig, `15` Place, `16` BlockItemSwitch, `17` Sleep, `18` Animation, `19` EntityAction, `20` NamedEntitySpawn, `21` PickupSpawn, `22` Collect, `23` VehicleSpawn, `24` MobSpawn, `25` EntityPainting
- `27..34`: `27` Position, `28` EntityVelocity, `29` DestroyEntity, `30` Entity, `31` RelEntityMove, `32` EntityLook, `33` RelEntityMoveLook, `34` EntityTeleport
- `38..40`: `38` EntityStatus, `39` AttachEntity, `40` EntityMetadata
- `50..54`: `50` PreChunk, `51` MapChunk, `52` MultiBlockChange, `53` BlockChange, `54` PlayNoteBlock
- `60..61`: `60` Explosion, `61` DoorChange
- `70..71`: `70` Bed, `71` Weather
- `100..106`: `100` OpenWindow, `101` CloseWindow, `102` WindowClick, `103` SetSlot, `104` WindowItems, `105` UpdateProgressbar, `106` Transaction
- `130..131`: `130` UpdateSign, `131` MapData
- `200`: `200` Statistic
- `255`: `255` KickDisconnect

### Custom Packet ID Ranges (`201..254`, plus `132..199` Reserve)

| Range | Owner | Notes |
| --- | --- | --- |
| `201..209` | **Core / Protocol** | Version handshake, capability negotiation, config sync |
| `210..217` | **Agent 1** | 8 packet IDs |
| `218..225` | **Agent 2** | 8 packet IDs |
| `226..233` | **Agent 3** | 8 packet IDs |
| `234..241` | **Agent 4** | 8 packet IDs |
| `242..249` | **Agent 5** | 8 packet IDs |
| `250..254` | **Agent 6** | 5 packet IDs |
| `132..199` | **Reserve** | Unassigned overflow pool (requires coordinator PR) |

### Rewind game modes

- Packet `201` is bidirectional. Its payload is one unsigned action byte followed by two signed 32-bit integers.
- Action `7` synchronizes the recipient's poison status from server to client. The first integer is `1` for active or `0` for cleared, and the second is reserved.
- State flag `16` advertises inventory gestures. Negotiated window clicks reuse packet `102` and carry actions `2..20` in the mouse button byte.
- The normal Beta login exchange advertises support using the client login seed field and the server login name field. Unmodified Beta peers continue using the standard Survival protocol.
- State flag `64` negotiates precise stair and slab placement. The client can set bit `8` of the horizontal face in packet `15` to indicate an upper-half hit. The packet layout stays the same.
- The server sets flag `32` in the state packet’s detail field to disable Photo Mode in the current dimension.
- Player NBT stores `RewindGameMode` as `0` (Survival), `1` (Creative), or `3` (Spectator). Omitted and unknown values load as Survival.
- Client world metadata stores the boolean `RewindAllowCheats` under `Data` in `level.dat`. An omitted value loads as Off.

---

## 4. Entity, TileEntity, Window, and Dimension IDs

### EntityList Numerical IDs (`EntityList.java`, `0..127`)
Vanilla occupies: `1` (Item), `9` (Painting), `10` (Arrow), `11` (Snowball), `20` (PrimedTnt), `21` (FallingSand), `40` (Minecart), `41` (Boat), `48` (Mob), `49` (Monster), `50` (Creeper), `51` (Skeleton), `52` (Spider), `53` (Giant), `54` (Zombie), `55` (Slime), `56` (Ghast), `57` (PigZombie), `90` (Pig), `91` (Sheep), `92` (Cow), `93` (Chicken), `94` (Squid), `95` (Wolf).

| Range | Owner |
| --- | --- |
| `58..63` | **Core / Shared** |
| `64..69` | **Agent 1** |
| `70..75` | **Agent 2** |
| `76..81` | **Agent 3** |
| `82..89` | **Agent 4** |
| `96..103` | **Agent 5** |
| `104..111` | **Agent 6** |

### TileEntity String IDs (`TileEntity.java`)
Vanilla uses `"Furnace"`, `"Chest"`, `"RecordPlayer"`, `"Trap"`, `"Sign"`, `"MobSpawner"`, `"Music"`, `"Piston"`.
Custom TileEntities **must** use a descriptive `Rewind<Feature>` ID (e.g., `"RewindKiln"`) registered in both client and server `TileEntity.java`.

### GUI Window Types (`Packet100OpenWindow.inventoryType`)
Vanilla occupies `0` (Chest/Basic), `1` (Workbench), `2` (Furnace), `3` (Dispenser).

| Range | Owner |
| --- | --- |
| `4..9` | **Core / Shared** |
| `10..19` | **Agent 1** |
| `20..29` | **Agent 2** |
| `30..39` | **Agent 3** |
| `40..49` | **Agent 4** |
| `50..59` | **Agent 5** |
| `60..69` | **Agent 6** |

### Dimensions (`WorldProvider`)
Vanilla occupies `0` (Overworld) and `-1` (Nether). Custom dimensions use positive IDs (`1..N`) coordinated via Core / ID Registry updates.

### DataWatcher IDs (`DataWatcher.java`, `0..31` per entity)
Never collide with superclass DataWatcher IDs (e.g., `Entity` uses `0` flags, `EntityLiving` / `EntitySheep` / `EntityWolf` use `16..18`). Always start subclass entity watch IDs at `20+`.

---

## 5. Texture Atlas Coordinates (`terrain.png` & `gui/items.png`)

Beta 1.7.3 renders blocks from `terrain.png` (256x256, 16x16 grid, indices `0..255`) and items from `gui/items.png` (256x256, 16x16 grid, indices `0..255`).
- In `gui/items.png`, vanilla uses sparse slots in rows `0..10`, `ItemDye` uses columns `14..15` across rows `4..11` (`78..191`), and records use row `15` (`240..241`). Rows `11..14` columns `0..13` (`176..189`, `192..205`, `208..221`, `224..237`) are free if using the vanilla atlas.
- The client extends both atlases to 32 rows at runtime. Slots `0..255` preserve the base atlas. Rewind sprites occupy `256..511`. Orange and light-blue wool keep their metadata and use terrain slots `261` and `262`.
- `RewindContent` binds names such as `rewind:slime_block` and `rewind:lapis_pickaxe` to the existing IDs on both sides. Block keys also resolve their inventory items. Saves and packets still store numeric IDs.
- Texture packs can provide `rewind/textures/block/<name>.png` and `rewind/textures/item/<name>.png`. The client falls back to the bundled Rewind sprites.

---

## 6. Configuration Conventions

1. **Client User Preferences (`options.txt`, managed by `GameSettings.java`)**:
   - Prefix new custom client options with `rewind.` (e.g., `rewind.fov:70`, `rewind.smoothLighting:true`) using `key:value` lines matching vanilla `GameSettings.loadOptions()` / `saveOptions()`.
   - Always provide safe defaults when a key is absent so existing Beta 1.7.3 `.minecraft/options.txt` files load without errors.
2. **Dedicated Server Settings (`server.properties`, managed by `PropertyManager.java`)**:
   - Prefix new server settings with `rewind-` in kebab-case (e.g., `rewind-enable-feature=true`) via `propertyManagerObj.getBooleanProperty` / `getIntProperty` / `getStringProperty`.
   - Always preserve existing vanilla `server.properties` keys (`server-ip`, `server-port`, `online-mode`, `spawn-animals`, `pvp`, `allow-flight`, `level-name`, `level-seed`, `spawn-monsters`, `allow-nether`).
3. **Gameplay / Feature Configs (`config/rewind.properties` or `rewind.cfg`)**:
   - Keep custom balancing/feature toggles in a single shared `java.util.Properties` file in the game working directory if needed outside `options.txt` / `server.properties`.
4. **Localization (`lang/en_US.lang`)**:
   - Beta 1.7.3 uses Java `.properties` format (`tile.<name>.name=Display Name`, `item.<name>.name=Display Name`), **not** JSON (`en_us.json`).
5. **Networking & Compatibility**:
   - When modifying multiplayer behavior, keep client and server packet definitions byte-for-byte compatible and avoid breaking vanilla Beta 1.7.3 `server.properties` / `options.txt` parsing.

| Client key | Default | When applied |
| --- | --- | --- |
| `rewind.rawMouseInput` | `false` | In-game camera input on a supported JInput backend |
| `rewind.depthPrecision` | `true` | Next client startup |
| `rewind.windowsMmcss` | `true` | Next Windows client startup |
| `rewind.tcpNoDelay` | `true` | Next multiplayer connection |
| `rewind.autosaveSeconds` | `30` | Local-world autosave scheduling |
| `rewind.photo.pauseButton` | `true` | Show the Photo Mode shortcut in the pause menu |
| `rewind.photo.rememberCamera` | `false` | Keep framing, environment adjustments, and filter settings across sessions |
| `rewind.photo.format` | `PNG` | Screenshot image format |
| `rewind.photo.scale` | `1.0` | Multiplier for both output dimensions, from 0.25 to 8 |
| `rewind.photo.width`, `rewind.photo.height` | `0` | Base pixel dimensions. `0` uses the corresponding window dimension |
| `rewind.photo.delay` | `2` | Number of frames to wait before capture |
| `rewind.photo.jpegQuality` | `95` | JPEG compression quality, from 0 to 100 |
| `rewind.photo.yaw`, `tilt`, `span`, `panX`, `panY`, `showPlayer`, `time`, `fog`, `filter`, `intensity` | Isometric view with world environment and no filter | Restored when **Remember camera** is on. Each key uses the `rewind.photo.` prefix |

| Dedicated server key | Default | When applied |
| --- | --- | --- |
| `rewind-tcp-no-delay` | `true` | Gameplay connections after server startup |
| `rewind-autosave-seconds` | `30` | World autosave scheduling after server startup |
| `rewind-photo-disabled-dimensions` | Empty | Comma-separated dimension IDs in which Rewind clients disable Photo Mode, such as `0,-1` |
