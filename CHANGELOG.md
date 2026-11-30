# Changelog

## Bug fixes, stability and performance update

- Bundle 16×16 sprites for all Rewind items and blocks, including the supplied Cyan Rose and Lapis tools.
- Display the selected item’s localized name above the hotbar and move it above the visible health, armor, and air rows.
- Correct Beta rendering, interface and input behavior while keeping the original renderer and the existing Photo Mode.
- Correct mining, drops, slabs, furnace container items, fluid propagation and entity behavior on the applicable game sides.
- Improve the existing gameplay socket path and preserve recoverable block-entity data during chunk loads.
- Add Rewind settings for the autosave interval, TCP buffering, raw mouse, depth precision and Windows MMCSS.
- Package an independent Windows scheduling bridge within the complete replacement client JAR. The dedicated server has its own complete build.
- Reconstruct RetroMCP v1.2 inputs using the checked-in hashes and package through the existing build scripts.

See [bug coverage](BUG_FIXES.md), [benchmark and platform procedures](PERFORMANCE.md), and [implementation provenance](CLEAN_ROOM_IMPLEMENTATION.md).
