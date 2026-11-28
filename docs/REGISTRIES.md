# Registries

Phase 0 reserves the mod ID `minecraft_rewind_beta` and the Java package `io.github.nirslandxd.rewind`. There are no new blocks, items, recipes, entities, dimensions, packet types, save tags, or key bindings.

Beta uses numeric runtime IDs in several engine tables and save structures. For each future allocation, record the feature owner, Rewind name, table and numeric ID, client and server applicability, serialization impact, and migration status here before integration. Check the pinned game classes and existing allocations for collisions. Treat shipped identifiers as persistent save data and test with a copied vanilla world before adding or migrating saved content.

| Table | Rewind allocation | Review owner |
| --- | --- | --- |
| Blocks, items, recipes and entities | None | Gameplay |
| Dimensions, mode IDs and save tags | None | Game modes |
| Input bindings and settings keys | None | Controller support with UI |
| Texture and shader identifiers | None | Shaders with UI |
