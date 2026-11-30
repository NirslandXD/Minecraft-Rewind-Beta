# Clean-room implementation

The behavior references were the public Modrinth descriptions and version changelogs listed below. Implementation work used the repository's reconstructed Beta 1.7.3 sources, its Stage 1 patches, and official API documentation. The reference mods' source repositories, JARs, assets, configuration and binaries were excluded from the implementation.

- [UniTweaks description](https://modrinth.com/mod/unitweaks)
- [UniTweaks public version and changelog metadata](https://api.modrinth.com/v2/project/unitweaks/version)
- [Windows Priority Boost description](https://modrinth.com/mod/windows-priority-boost)
- [Windows Priority Boost public version and changelog metadata](https://api.modrinth.com/v2/project/windows-priority-boost/version)
- [Microsoft MMCSS documentation](https://learn.microsoft.com/en-us/windows/win32/procthread/multimedia-class-scheduler-service)
- [Microsoft game-thread registration API](https://learn.microsoft.com/en-us/windows/win32/api/avrt/nf-avrt-avsetmmthreadcharacteristicsw)
- [Microsoft same-thread reversion API](https://learn.microsoft.com/en-us/windows/win32/api/avrt/nf-avrt-avrevertmmthreadcharacteristics)

Game changes are tracked as per-file diffs and original overlays. The existing RetroMCP v1.2 toolchain reconstructs the client and dedicated server separately from checksum-verified inputs. ASM artifacts declared by the existing launcher metadata were fetched from Maven Central and compared against their pinned hashes.

The Windows implementation uses an original JNI bridge compiled from `src/native/rewind_mmcss.c`. It loads the system AVRT library, resolves both required exports, and calls the documented registration API with the Games task on the same thread that calls the Beta render loop. Java retains the registration until leaving that loop. The native bridge keeps the AVRT module and token alive together, then reverts and releases both during shutdown. The normal client build cross-compiles and embeds separate PE libraries for x86, x86-64 and ARM64.

The empty armor-slot artwork is an original four-icon transparent atlas under `src/resources/client/rewind/armor_slots.png`. The existing texture-pack loader can override that asset path.
