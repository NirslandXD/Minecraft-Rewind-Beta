# Asset audit

Inspected the supplied **Beta Rewind 1.0.0** Modrinth archive. SHA-256 `52fe14e079091d1a3b959be19803d1a5e24de776e8906fb90a5671e463de949f`. The manifest targets Minecraft **1.20.1** and Fabric Loader **0.18.4**. It indexes **43** downloads and embeds **4,336** override files, all in `overrides/`. The archive contains no embedded mod JARs. Its modern mods, datapacks, and resource packs target different APIs and asset formats from Beta 1.7.3.

| Material inspected | Phase 0 assessment |
| --- | --- |
| `overrides/config/fancymenu/customization/` | Title, pause, controls and other layouts are usable as behavioral references for original Beta UI work. Review the provenance of individual graphics before porting. |
| `overrides/kubejs/assets/kubejs/textures/` and `overrides/addons/Rewind Content Pack Vol. 1/` | Cyan rose and four lapis-tool sprites are specific candidates for porting into Beta texture atlases if authorship and permission are confirmed. Separate these from the pack's `assets/minecraft` dye and wool overrides. |
| `overrides/config/paxi/datapacks/` and KubeJS scripts | Recipes, loot, achievements, structure exclusions and world presets can serve as design references. Reimplement applicable behavior independently against Beta's code and data formats. |
| Paxi `ProgrammerArt`, `Beta Textures`, `OldFoodTextures` and `Music Revised` | Hold imported textures, sounds and derivative content outside the project. Obtain vanilla content from the authorized game installation. |
| `Controlify Virtual Keyboard Fix`, Controlify settings and `gamecontrollerdatabase.txt` | Input layouts and button choices can inform the controller workstream. Review the provenance and upstream license of any dataset or image chosen for direct reuse. |
| Sodium and Iris settings, modern shader files, and the manifest's third-party mods | Reference material for requirements only. Separate compatibility and licensing review is required for any independent dependency proposed for Beta. |

The pack contains 1,278 PNGs, 126 OGGs, and 467 NBT files. The archive provided no blanket redistribution permission. **Zero assets were cleared for redistribution or imported.** Record an upstream URL, author, permission or license, path, and required attribution for each candidate before changing the artifact allowlist. An indexed download is an installation reference. Its license must be reviewed independently of the pack.

Reproduce the inventory in cloud scratch using `python3 scripts/inspect_mrpack.py path/to/pack.mrpack`. The script reads metadata and lists override paths without unpacking the archive or downloading its mods.

References [Modrinth pack format](https://support.modrinth.com/en/articles/8802351-modrinth-modpack-format-mrpack) and [Minecraft Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines).
