# Minecraft Rewind Beta

A cloud-first continuation of Minecraft Java Edition **Beta 1.7.3**. This integration preview uses the official Beta client with Babric and adds singleplayer Creative and Spectator modes, a mode switcher, a chat editor and local commands. See the [preview verification record](docs/INTEGRATION-PREVIEW.md) for test coverage and outstanding release work.

## Develop in Codex Cloud

Use Linux x86-64 with Python 3.11 or later, Java 21 for build tools, and `tar`. The setup script downloads the locked Azul Zulu Java 8 JDK for both compilation and client execution. Downloads need access to Mojang, Azul, Fabric, Glass Launcher and, for optional decompilation, Maven Central.

```sh
python3 scripts/rewind.py setup
python3 scripts/rewind.py build
python3 -m unittest discover -s tests -v
python3 scripts/rewind.py sources
```

Setup creates the named compilation JAR under `.work/dev/`. The optional `sources` command decompiles it for private reference. Develop original changes under `src/main/java/`. Re-run setup after changing pins or starting a clean checkout.

For the launch smoke test, use Xvfb, Xauth, xrandr (x11-xserver-utils), Mesa software GLX, and the X11 libraries needed by LWJGL 2:

```sh
xvfb-run -a -s '-screen 0 1024x768x24 +extension GLX' python3 scripts/rewind.py smoke
```

## Download and install

Open the **Build Beta baseline** run in GitHub Actions and download **minecraft-rewind-beta-mod** from **Artifacts**. Unzip the Actions download and place `rewind-beta.jar` in the `mods/` directory of a [Babric](https://babric.github.io/use/installer/) (Loader 0.15.6-babric.2) Beta 1.7.3 client instance using Java 8. Obtain the game through an authorized launcher and use an entitled account. The artifact contains Rewind classes and metadata. GitHub enables the **Run workflow** button once the workflow is present on the default branch.

## Project reference

- [Architecture](docs/ARCHITECTURE.md) and [baseline verification](docs/BASELINE.md)
- [Game modes, chat and commands](docs/AGENT-3.md)
- [Modpack inventory and reuse decisions](docs/ASSETS.md)
- [Registry rules](docs/REGISTRIES.md) and [agent integration](docs/INTEGRATION.md)
- [Roadmap](docs/ROADMAP.md) and [agent instructions](AGENTS.md)
