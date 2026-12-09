package org.axolotl.helpers;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.jar.JarFile;
import org.axolotl.implement.CompileMod;

/** Loads every Axolotl mod JAR directly inside a mods directory. */
public final class ModLoader {
    private static final String METADATA_FILE = "axolotl.json";
    private static final List<LoadedMod> LOADED = new ArrayList<>();

    private ModLoader() {}

    /** Loads all *.jar files from {@code ./mods}, in filename order. */
    public static List<LoadedMod> loadMods() throws IOException {
        return loadMods(Path.of("mods"));
    }

    /** Loads all valid JARs directly inside the supplied directory. */
    public static synchronized List<LoadedMod> loadMods(Path directory) throws IOException {
        Path modsDirectory = directory.toAbsolutePath().normalize();
        Files.createDirectories(modsDirectory);
        List<Path> jars;
        try (var paths = Files.list(modsDirectory)) {
            jars = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar"))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(java.util.Locale.ROOT)))
                    .toList();
        }

        for (Path jar : jars) {
            if (LOADED.stream().anyMatch(mod -> mod.jarPath().equals(jar))) {
                continue;
            }
            try {
                LoadedMod loaded = loadMod(jar);
                LOADED.add(loaded);
                System.out.println("Loaded Axolotl mod " + loaded.metadata().id() + " from " + jar.getFileName());
            } catch (Exception | LinkageError exception) {
                System.err.println("Could not load Axolotl mod " + jar + ": " + exception);
                exception.printStackTrace(System.err);
            }
        }
        return List.copyOf(LOADED);
    }

    /** Returns a snapshot of successfully loaded mods. */
    public static synchronized List<LoadedMod> loadedMods() {
        return List.copyOf(LOADED);
    }

    /** Calls disable hooks and closes mod class loaders in reverse load order. */
    public static synchronized void unloadMods() {
        for (int i = LOADED.size() - 1; i >= 0; i--) {
            LoadedMod mod = LOADED.get(i);
            try {
                mod.instance().onDisable();
            } catch (Throwable exception) {
                System.err.println("Error disabling Axolotl mod " + mod.metadata().id() + ": " + exception);
                exception.printStackTrace(System.err);
            } finally {
                mod.context().events().unregisterOwner(mod.instance());
                try {
                    mod.classLoader().close();
                } catch (IOException exception) {
                    System.err.println("Could not close class loader for " + mod.metadata().id() + ": " + exception);
                }
            }
        }
        LOADED.clear();
    }

    private static LoadedMod loadMod(Path jarPath) throws Exception {
        ModMetadata metadata = readMetadata(jarPath);
        URLClassLoader classLoader = new URLClassLoader(
                new java.net.URL[]{jarPath.toUri().toURL()}, ModLoader.class.getClassLoader());
        AxolotlMod mod = null;
        ModContext context = null;
        try {
            Class<?> type = Class.forName(metadata.main(), true, classLoader);
            if (!AxolotlMod.class.isAssignableFrom(type)) {
                throw new IllegalArgumentException(metadata.main() + " must implement " + AxolotlMod.class.getName());
            }
            mod = (AxolotlMod) type.getDeclaredConstructor().newInstance();
            context = new ModContext(metadata, CompileMod.events(), metadata.config());
            mod.onLoad(context);
            mod.onEnable();
            return new LoadedMod(metadata, mod, context, classLoader, jarPath);
        } catch (Throwable error) {
            if (context != null && mod != null) {
                context.events().unregisterOwner(mod);
            }
            try {
                classLoader.close();
            } catch (IOException closeError) {
                error.addSuppressed(closeError);
            }
            if (error instanceof Exception exception) {
                throw exception;
            }
            if (error instanceof Error fatal) {
                throw fatal;
            }
            throw new AssertionError(error);
        }
    }

    private static ModMetadata readMetadata(Path jarPath) throws IOException {
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            var entry = jar.getJarEntry(METADATA_FILE);
            if (entry == null || entry.isDirectory()) {
                throw new IOException("Missing " + METADATA_FILE);
            }
            Object parsed;
            try (InputStream input = jar.getInputStream(entry)) {
                parsed = JsonParser.parse(new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (IllegalArgumentException exception) {
                throw new IOException("Invalid " + METADATA_FILE + ": " + exception.getMessage(), exception);
            }
            if (!(parsed instanceof Map<?, ?> map)) {
                throw new IOException(METADATA_FILE + " root must be a JSON object");
            }
            String id = stringField(map, "id");
            String name = stringField(map, "name");
            String version = stringField(map, "version");
            String main = stringField(map, "main");
            Map<String, Object> config = new LinkedHashMap<>();
            Object rawConfig = map.get("config");
            if (rawConfig != null) {
                if (!(rawConfig instanceof Map<?, ?> values)) {
                    throw new IOException("Metadata field 'config' must be an object");
                }
                for (var entryValue : values.entrySet()) {
                    if (!(entryValue.getKey() instanceof String key)) {
                        throw new IOException("Config keys must be strings");
                    }
                    config.put(key, entryValue.getValue());
                }
            }
            return new ModMetadata(id, name, version, main, config);
        }
    }

    private static String stringField(Map<?, ?> map, String field) throws IOException {
        Object value = map.get(field);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IOException("Metadata field '" + field + "' must be a non-empty string");
        }
        return text;
    }

    public record LoadedMod(ModMetadata metadata, AxolotlMod instance, ModContext context,
                            URLClassLoader classLoader, Path jarPath) {
        public LoadedMod {
            Objects.requireNonNull(metadata);
            Objects.requireNonNull(instance);
            Objects.requireNonNull(context);
            Objects.requireNonNull(classLoader);
            Objects.requireNonNull(jarPath);
        }
    }
}
