## Loading all mods

At application startup, the host must call `ModLoader.loadMods()` (or `ModLoader.loadMods(path)`). Axolotl scans the immediate contents of that directory for every `.jar`, sorts them by filename, and attempts each independently; a broken JAR is reported and does not stop other JARs from loading. Put each Axolotl mod JAR directly in `mods/` (not inside a nested folder). The returned list and `ModLoader.loadedMods()` contain successful loads.

This loader is an API component, not a Minecraft/Fabric/Forge bootstrap. Minecraft will not call it automatically: a platform-specific host/adapter still needs to invoke it and provide the game hooks described above.
