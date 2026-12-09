# Axolotl

A small Java mod-loader API. The core is deliberately independent of a particular Minecraft version or mod platform; a Fabric/Forge/NeoForge adapter supplies the game hooks and posts events through `CompileMod`.

## Build

Requires JDK 17+ and Maven:

```sh
mvn test
mvn package
```

The API artifact is `org.axolotl:axolotl-api:1.0.0`. Build the example mod against that artifact, then package its `axolotl.json` at the root of the mod JAR and place the JAR in `mods/`.

## Mod entry point

A mod JAR must include `axolotl.json` with non-empty `id`, `name`, `version`, and `main` fields. `main` must implement `org.axolotl.helpers.AxolotlMod` and have a public no-argument constructor. Optional `config` is made available through `ModContext`.

`ModLoader.loadMods()` scans `./mods`; the overload accepts a directory. Successful class loaders remain open for the mod lifetime. Invalid JARs are reported and skipped without stopping other mods. `ModLoader.unloadMods()` calls disable hooks, unregisters listeners owned by each mod, and closes loaders.

## Game adapter contract

The API does not include Minecraft classes because their packages and rendering hooks vary by game version/platform. An adapter must initialize/load mods at game startup and forward events to the shared API:

* Call `CompileMod.fireBlockMined(blockId, x, y, z)` after a block is mined.
* Call `CompileMod.fireKeyPressed(keyCode)` once for each key press. The portable API defines `CompileMod.KEY_I` as GLFW's I key code (`73`).
* Call `CompileMod.fireBlockRender(blockId, x, y, z)` immediately before rendering a block and skip vanilla rendering when the returned event is cancelled.

Without that platform adapter, the standalone API and mod JAR loader run, but no Minecraft behavior is changed. The X-ray example toggles on/off with I and logs the current state; make sure the adapter forwards keyboard input while the game window is focused.

## X-ray example

`examples/xray-mod` contains an API mod that cancels rendering for blocks outside its `visibleBlocks` allowlist, leaving configured ores visible while enabled. It demonstrates the render and keyboard event contract; it will affect the game only when a compatible adapter calls those hooks. Use only in worlds/servers where this is permitted.
