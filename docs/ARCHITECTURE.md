# Architecture

Minecraft Rewind Beta compiles against the original Beta 1.7.3 client. Setup verifies the official Mojang metadata and client checksum, remaps the client from its obfuscated names to Babric intermediary names, then to Barn names. Original Java 8 mod code compiles against the named JAR. Tiny Remapper's Mixin extension maps the classes and injection selectors back to intermediary for installation. Babric Loader applies the mod at runtime to the locally obtained game.

| Toolchain | Engine access | Phase 0 decision |
| --- | --- | --- |
| RetroMCP-Java | Decompiles and recompiles full game sources, with Java 8 and reobfuscation support | Viable for whole-class surgery. A source fork would require a separate private source reconstruction and patch review process. |
| Babric | Beta 1.7.3-specific Loader and mappings. Mixin supports targeted additions and changes in engine methods. | Selected for direct engine access, a mod-only artifact, and independent work on narrow hooks. The build uses pinned Babric components with Python, javac and Tiny Remapper. |
| Ornithe | Ploceus, Feather and Calamus support old versions, including Beta 1.7.3, with additional deobfuscation tools. | Viable if cross-version support becomes a goal. Treat its mapping namespace as a separate target. |

See [RetroMCP-Java](https://github.com/MCPHackers/RetroMCP-Java), [Babric](https://babric.github.io/), [Barn](https://github.com/babric/barn), and [Ornithe](https://ornithemc.net/).

The client owns the Phase 0 single-player environment. Dedicated-server reconstruction and networking compatibility need their own authorized source, mappings, tests, and support decision. StationAPI is available for evaluation when a specific registry or lifecycle hook needs it.

Use original classes for feature logic and small Mixins at integration points. Prefer one owner per engine hook. Coordinate shared renderer and input boundaries before changing them. The title-screen probe observes the existing render path only when launched with the smoke flag.
