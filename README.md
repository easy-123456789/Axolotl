# Axolotl

Axolotl is a Java 17 mod API and loader. It loads Axolotl-compatible mod JARs; it is not itself a Fabric/Forge/NeoForge bootstrap, so a Minecraft adapter must call `ModLoader.loadMods()` and post game events.

## Load mods

At application startup, the host should call `ModLoader.loadMods()` (or `ModLoader.loadMods(path)`). It scans the immediate contents of the supplied directory for `.jar` files in filename order. Each mod JAR must contain an `axolotl.json` manifest with non-empty `id`, `name`, `version`, and `main` fields; `main` must implement `AxolotlMod`. `onLoad` runs before `onEnable`. Call `ModLoader.unloadMods()` during shutdown.

The default directory is `./mods`. The loader does not automatically integrate with Minecraft or load arbitrary Fabric/Forge mods.

## Install the `axolotl` command (Linux/macOS)

Install Java 17 and Maven, then run this from a checkout:

```sh
sh install.sh
```

The installer builds and installs the API into your local Maven repository, then places the launcher in `~/.local/bin` (or `$XDG_BIN_HOME`). Ensure that directory is on your `PATH`.

## CLI usage

```sh
axolotl import <path_to_jar> <minecraft_version>
axolotl compile <mod_folder>
```

`import` copies an Axolotl mod JAR into the Minecraft `mods` folder (Windows `%APPDATA%/.minecraft/mods`, macOS `~/Library/Application Support/minecraft/mods`, or Linux `~/.minecraft/mods`). Set `MINECRAFT_DIR` to select another game directory. The supplied Minecraft version is displayed for reference; manifests do not currently define a compatibility range, so Axolotl cannot verify that the mod supports that version. Existing files are not overwritten.

`compile` builds a Maven mod project with `mvn package` (or the project's Maven wrapper) and writes the result under its `target/` directory. Ensure the project depends on `org.axolotl:axolotl-api:1.0.0` and includes `axolotl.json` as a JAR resource.

## Example mod project

`examples/xray-mod` shows the manifest and API usage. Its `pom.xml` uses the Axolotl API with `provided` scope, as a mod should.
