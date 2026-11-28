# Baseline record

| Input | Pin or role |
| --- | --- |
| Original client | Mojang launcher metadata for `b1.7.3`. Client SHA-1 `43db9b498cb67058d2e12d394e6507722e71bb45`. |
| Loader and mappings | Babric Loader 0.15.6-babric.2, Babric intermediary for b1.7.3, Barn b1.7.3+build.8 |
| Tool Java | Java 21 on Linux x86-64 |
| Compiler and client Java | Azul Zulu 8u492-b09 |
| Remapping and source inspection | Tiny Remapper 0.10.4 and optional Vineflower 1.10.1 |
| Graphics and input | Babric LWJGL 2.9.4-babric.1, JInput 2.0.5 and Linux natives |

All downloaded software inputs have a pinned checksum in [the dependency lock](../toolchain/dependencies.json). The client runs from a disposable instance with no account secrets. The build artifact contains the mod class and two mod descriptors. Local downloads, mapped JARs, decompiled sources, and test instances stay under `.work/`.

## Verification

- Executed setup and compilation in Codex Cloud. The official client passed checksum validation and remapped through intermediary to Barn names. The Rewind Mixin compiled and remapped to intermediary.
- Ran three automated tests covering the mod archive and Java 8 bytecode, rejection of unauthorized archive entries, and the Modrinth inventory.
- The Actions workflow is configured to launch the installed artifact against the original client under Xvfb and Mesa. It checks a marker emitted after the title-screen render method returns and requires a software renderer. This scope covers startup and one title-screen render, with no world, sound, multiplayer, peripheral, or shader verification.
