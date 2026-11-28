# Registries

Rewind reserves the mod ID `minecraft_rewind_beta` and the Java package `io.github.nirslandxd.rewind`.

Beta uses numeric runtime IDs in several engine tables and save structures. For each future allocation, record the feature owner, Rewind name, table and numeric ID, client and server applicability, serialization impact, and migration status here before integration. Check the pinned game classes and existing allocations for collisions. Treat shipped identifiers as persistent save data and test with a copied vanilla world before adding or migrating saved content.

| Table | Rewind allocation | Review owner |
| --- | --- | --- |
| Blocks, items, recipes and entities | None | Gameplay |
| Dimensions | None | Game modes |
| Local mode IDs and save tags | `Data.RewindGameMode` in `level.dat`. Survival 0, Creative 1, Spectator 3. Missing and unknown values open as Survival. The next Survival save omits the tag. | Game modes |
| Packet IDs | None | Integrator |
| Input bindings and settings keys | F3 + F4 local mode switcher and slash to open chat. Neither adds a saved binding. | Game modes, controller support and UI |
| Texture and shader identifiers | None | Shaders with UI |
