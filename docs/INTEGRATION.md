# Integrating six workstreams

Each agent starts from the same reviewed baseline in a separate branch or cloud checkout. The directories below become package boundaries under `io.github.nirslandxd.rewind` when implementation starts.

| Agent | Package | Owns | Coordinate with |
| --- | --- | --- | --- |
| Gameplay | `gameplay` | Blocks, items, recipes and game rules | Game modes for rules and persistence |
| Performance | `performance` | Profiling, tick and chunk costs, render benchmarks | Gameplay and shaders for shared hot paths |
| Game modes | `modes` | Mode state, world creation and save behavior | Gameplay and UI for mode contracts |
| UI | `ui` | Screens, HUD, text and settings presentation | Controller support for navigation and focus |
| Controller support | `controller` | Device detection, input actions and bindings | UI and gameplay for action semantics |
| Shaders | `shader` | Rendering hooks, shader lifecycle and fallback | Performance for GL state and measurement |

Keep feature logic in the assigned package. Submit proposed hooks with the mapped class, method descriptor, injection point, and known shared state. Agree on one hook owner when two branches touch the same method. The integrator edits shared Mixin metadata, the dependency lock, the artifact allowlist, and registry allocations as the feature branches land.

Each PR records its artifact, test commands, launch result, and any save or rendering behavior it changes. Re-test merged hooks on the current base. Run software GL smoke in CI and require separate evidence for hardware or GPU-dependent behavior. For a save-affecting PR, exercise a new world and a copy of an existing Beta world.
