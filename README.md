# Axolotl

Axolotl is a Java 17 mod API and loader. It loads Axolotl-compatible mod JARs; it is not itself a Fabric/Forge/NeoForge bootstrap, so a Minecraft adapter must call `ModLoader.loadMods()` and post game events.

## Load mods

At application startup, the host should call `ModLoader.loadMods()` (or `ModLoader.loadMods(path)`). It scans the immediate contents of the supplied directory for `.jar` files in filename order. Each mod JAR must contain an `axolotl.json` manifest with non-empty `id`, `name`, `version`, and `main` fields; `main` must implement `AxolotlMod`. `onLoad` runs before `onEnable`. Call `ModLoader.unloadMods()` during shutdown.

The default directory is `./mods`. The loader does not automatically integrate with Minecraft or load arbitrary Fabric/Forge mods.

## Install the `axolotl` command (Linux/macOS)

Install a Java 17 JDK, then run this from a checkout:

```sh
sh install.sh
```

The installer compiles Axolotl with `javac` and `jar` from the JDK; Maven is not needed. It places the launcher in `~/.local/bin` (or `$XDG_BIN_HOME`). Ensure that directory is on your `PATH`.

## CLI usage

```sh
axolotl import <path_to_jar> <minecraft_version>
axolotl compile <mod_folder>
```

`import` copies an Axolotl mod JAR into the Minecraft `mods` folder (Windows `%APPDATA%/.minecraft/mods`, macOS `~/Library/Application Support/minecraft/mods`, or Linux `~/.minecraft/mods`). Set `MINECRAFT_DIR` to select another game directory. The supplied Minecraft version is displayed for reference; manifests do not currently define a compatibility range, so Axolotl cannot verify that the mod supports that version. Existing files are not overwritten.

`compile` compiles Java files under `src/main/java` and packages the compiled classes plus `src/main/resources` into `target/<mod-folder-name>.jar`. It requires a Java 17 JDK and the Axolotl API classes on the compiler classpath (normally provided by the Axolotl runtime installation); it does not invoke Maven or use `pom.xml`.

## Example mod project

`examples/xray-mod` shows the manifest and API usage. Its `pom.xml` is included for IDE/Maven compatibility, but the Axolotl CLI itself does not require Maven.
