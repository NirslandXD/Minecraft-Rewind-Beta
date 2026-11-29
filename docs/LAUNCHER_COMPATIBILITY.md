# Beta 1.7.3 & Prism Launcher Compatibility Verification

This project builds **complete replacement JARs** (`build/minecraft.jar` for the client and `build/minecraft_server.jar` for the dedicated server) rather than partial patch ZIPs or Fabric/Forge/Babric mods.

---

## 1. Prism Launcher Beta 1.7.3 Baseline Configuration

Prism Launcher launches vanilla Beta 1.7.3 using `net.minecraft/b1.7.3.json` (`https://meta.prismlauncher.org/v1/net.minecraft/b1.7.3.json`), whose critical requirements are:

| Field / Requirement | Beta 1.7.3 Launcher Spec | How Our Build Satisfies It |
| --- | --- | --- |
| **Java Runtime** | `"compatibleJavaMajors": [8]`, `"compatibleJavaName": "jre-legacy"` | All compiled/reobfuscated classes use `-source=8 -target=8` (`--release 8`), guaranteeing classfile major version `<= 52` (vanilla untouched classes are `49`, recompiled/new classes are `52`). |
| **Launch Traits** | `"+traits": ["legacyLaunch", "texturepacks", "legacyServices"]` | Preserves `net.minecraft.client.Minecraft`, `net.minecraft.client.MinecraftApplet`, and `Minecraft.main(String[])` without any external modloader entrypoint. |
| **JAR Signature Hygiene** | Modified client JARs fail with `SecurityException` if Mojang signatures remain | RetroMCP `build -fullbuild=true` strips `META-INF/MOJANG_C.SF`, `META-INF/MOJANG_C.DSA`, `META-INF/CODESIGN.SF`, and `META-INF/CODESIGN.DSA`. |
| **Bundled Client Libraries & Assets** | `paulscode/*`, `com/jcraft/*`, `terrain.png`, `gui/*`, `lang/*`, `title/*`, `pack.png` must remain inside `minecraft.jar` | `-fullbuild=true` starts from the verified vanilla `jars/minecraft.jar`, overlays all reobfuscated classes and custom resources, and retains every vanilla entry (`832` entries in baseline build). |
| **Server Entrypoint** | `java -jar minecraft_server.jar nogui` | `build/minecraft_server.jar` retains `META-INF/MANIFEST.MF` with `Main-Class: net.minecraft.server.MinecraftServer` and all `450` vanilla entries, verified via headless server boot. |

---

## 2. Installing the Custom Client JAR in Prism Launcher

1. Build both JARs and run the verification scripts.
   - Windows: `.\scripts\build.ps1` then `.\scripts\verify.ps1`
   - Linux/macOS: `./scripts/build.sh` then `./scripts/verify.sh`
2. In **Prism Launcher**, create a clean **Minecraft Beta 1.7.3** instance (select a Java 8 runtime for the client).
3. Open **Edit Instance -> Version**.
4. Select **Minecraft (b1.7.3)** and click **Replace minecraft.jar** on the right sidebar.
5. Choose `build/minecraft.jar` from this repository.
6. Launch the instance normally. Do **not** install Fabric, Forge, or Babric on this instance.

> **Important**: `build/minecraft.jar` and `build/minecraft_server.jar` are for personal use with your own Minecraft installation. Keep both generated JARs out of Git.

---

## 3. Automated Compatibility Checks (`verify.ps1` / `verify.sh`)

Every CI run and local `./scripts/verify.sh` / `.\scripts\verify.ps1` run executes:
1. `PatchTool verify-lock` — confirms `RetroMCP-Java-CLI.jar` (`v1.2`), `mappings.tiny`, `exceptions.exc`, `version.json`, `jars/minecraft.jar`, and `jars/minecraft_server.jar` match pinned SHA-256 checksums.
2. `PatchTool verify-jar` — streams all entries via `JarFile(..., true)`, rejects leftover `MOJANG_C.*` / `CODESIGN.*` signatures, asserts every `.class` entry has major version `<= 52`, confirms all vanilla entries are present, and validates client/server entrypoints and `Main-Class`.
3. `ClientProbe` — loads `net.minecraft.client.Minecraft`, `net.minecraft.client.MinecraftApplet`, obfuscated `uu` (`Block`), and reflects `Minecraft.main(String[])` against `build/minecraft.jar` + `libraries/`.
4. `PatchTool smoke-server` — launches `build/minecraft_server.jar nogui` headlessly, waits for world + Nether generation (`Done (`), sends `stop`, and verifies clean exit code `0`.
