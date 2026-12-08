package org.axolotl.helpers;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.jar.JarFile;
import java.lang.reflect.Method;

public final class ModLoader {

    private ModLoader() {}

    public static void loadMods() throws IOException {
        Path modsDirectory = Path.of("mods").toAbsolutePath();
        Files.createDirectories(modsDirectory);

        try (var jars = Files.list(modsDirectory)) {
            for (Path jarPath : jars
                    .filter(path -> path.toString().toLowerCase().endsWith(".jar"))
                    .toList()) {
                loadMod(jarPath);
            }
        }
    }

    private static void loadMod(Path jarPath) throws IOException {
        String entryClass;

        try (JarFile jar = new JarFile(jarPath.toFile())) {
            var metadataEntry = jar.getJarEntry("axolotl.json");

            if (metadataEntry == null) {
                System.err.println("Missing axolotl.json: " + jarPath);
                return;
            }

            try (var reader = new InputStreamReader(
                    jar.getInputStream(metadataEntry),
                    StandardCharsets.UTF_8)) {
                Object parsed = JsonParser.parse(readerToString(reader));
                if (!(parsed instanceof Map<?, ?> metadata)) {
                    return;
                }

                Object value = metadata.get("main");
                if (!(value instanceof String)) {
                    System.err.println("Missing main entry class: " + jarPath);
                    return;
                }

                entryClass = (String) value;
            }
        }

        try (URLClassLoader loader = new URLClassLoader(
                new java.net.URL[]{jarPath.toUri().toURL()},
                ModLoader.class.getClassLoader())) {

            Class<?> mainClass = Class.forName(entryClass, true, loader);
            Object mod = mainClass.getDeclaredConstructor().newInstance();

            invokeOptional(mod, "onLoad");
            invokeOptional(mod, "onStart");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to run mod: " + jarPath, e);
        }
    }

    private static void invokeOptional(Object mod, String methodName) throws ReflectiveOperationException {
        try {
            Method method = mod.getClass().getMethod(methodName);
            method.invoke(mod);
        } catch (NoSuchMethodException ignored) {
            // This hook is optional.
        }
    }

    private static String readerToString(InputStreamReader reader) throws IOException {
        StringBuilder result = new StringBuilder();
        char[] buffer = new char[8192];

        int read;
        while ((read = reader.read(buffer)) != -1) {
            result.append(buffer, 0, read);
        }

        return result.toString();
    }
}
