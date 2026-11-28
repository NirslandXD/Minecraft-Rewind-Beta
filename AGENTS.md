# Minecraft Rewind Beta

This repository targets the original Minecraft Java Edition Beta 1.7.3 client. [Integration](docs/INTEGRATION.md) assigns six workstreams and defines how their changes land together.

- Build on Linux x86-64 with `python3 scripts/rewind.py setup`, then `python3 scripts/rewind.py build` and `python3 -m unittest discover -s tests -v`. Use the GitHub Actions software-rendered client smoke test.
- Write original Java 8 code using Barn names. Use `python3 scripts/rewind.py sources` for private inspection and include the mapped target and full descriptor in PRs that change a Mixin.
- Keep original and mapped game JARs, generated sources, natives, unapproved assets, pack overrides, and runtime data out of commits and Actions artifacts.
- Keep Java code under `io.github.nirslandxd.rewind`. Coordinate changes to mixin configuration, engine hook points, the asset allowlist, registry IDs, and dependency pins with the integrator.
- Report which tests ran and what they covered. A software-rendered menu frame verifies startup and the Phase 0 hook. It gives no evidence about world rendering, controls, shaders, or GPU drivers.
