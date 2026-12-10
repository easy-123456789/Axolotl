package org.axolotl.cli;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.jar.JarFile;
import org.axolotl.helpers.JsonParser;

/** Command-line entry point for installing Axolotl mods and compiling mod projects. */
public final class Axolotl {
    private Axolotl() {}

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Exception exception) {
            System.err.println("axolotl: " + exception.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args) throws Exception {
        if (args.length == 0 || "help".equals(args[0]) || "--help".equals(args[0]) || "-h".equals(args[0])) {
            printUsage();
            return;
        }
        switch (args[0]) {
            case "import" -> {
                if (args.length != 3) {
                    throw new IllegalArgumentException("Usage: axolotl import <path_to_jar> <minecraft_version>");
                }
                importMod(Path.of(args[1]), args[2]);
            }
            case "compile" -> {
                if (args.length != 2) {
                    throw new IllegalArgumentException("Usage: axolotl compile <mod_folder>");
                }
                compileMod(Path.of(args[1]));
            }
            default -> throw new IllegalArgumentException("Unknown command: " + args[0] + ". Run 'axolotl help' for usage.");
        }
    }

    private static void importMod(Path source, String minecraftVersion) throws IOException {
        Path jar = source.toAbsolutePath().normalize();
        if (minecraftVersion.isBlank()) {
            throw new IllegalArgumentException("Minecraft version must not be blank");
        }
        if (!Files.isRegularFile(jar) || !jar.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
            throw new IOException("Not a JAR file: " + jar);
        }

        // The Axolotl runtime can only load JARs which implement its API and contain its manifest.
        try (JarFile archive = new JarFile(jar.toFile())) {
            var manifest = archive.getJarEntry("axolotl.json");
            if (manifest == null || manifest.isDirectory()) {
                throw new IOException("This is not an Axolotl mod: missing axolotl.json in " + jar.getFileName());
            }
            try (var input = archive.getInputStream(manifest)) {
                JsonParser.parse(new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (IllegalArgumentException exception) {
                throw new IOException("Invalid axolotl.json: " + exception.getMessage(), exception);
            }
        }

        Path modsDirectory = minecraftDirectory().resolve("mods");
        Files.createDirectories(modsDirectory);
        Path destination = modsDirectory.resolve(jar.getFileName());
        if (Files.exists(destination)) {
            throw new IOException("A mod with this filename is already installed: " + destination);
        }
        Files.copy(jar, destination, StandardCopyOption.COPY_ATTRIBUTES);
        System.out.println("Imported " + jar.getFileName() + " to " + destination);
        System.out.println("Minecraft version requested: " + minecraftVersion
                + " (Axolotl manifests currently do not declare version compatibility; verify it yourself.)");
    }

    private static Path minecraftDirectory() {
        String override = System.getenv("MINECRAFT_DIR");
        if (override != null && !override.isBlank()) {
            return Path.of(override).toAbsolutePath().normalize();
        }
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        Path home = Path.of(System.getProperty("user.home"));
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            return (appData == null || appData.isBlank() ? home : Path.of(appData)).resolve(".minecraft");
        }
        if (os.contains("mac")) {
            return home.resolve("Library/Application Support/minecraft");
        }
        return home.resolve(".minecraft");
    }

    private static void compileMod(Path folder) throws Exception {
        Path project = folder.toAbsolutePath().normalize();
        if (!Files.isDirectory(project) || !Files.isRegularFile(project.resolve("pom.xml"))) {
            throw new IOException("Mod folder must contain a Maven pom.xml: " + project);
        }

        Path wrapper = project.resolve(isWindows() ? "mvnw.cmd" : "mvnw");
        String executable = Files.isRegularFile(wrapper) ? wrapper.toString() : (isWindows() ? "mvn.cmd" : "mvn");
        Process process = new ProcessBuilder(executable, "-f", project.resolve("pom.xml").toString(), "package")
                .directory(project.toFile())
                .inheritIO()
                .start();
        int result = process.waitFor();
        if (result != 0) {
            throw new IOException("Maven build failed with exit code " + result);
        }
        System.out.println("Compiled mod project: " + project.resolve("target"));
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win");
    }

    private static void printUsage() {
        System.out.println("Axolotl mod tools\n"
                + "  axolotl import <path_to_jar> <minecraft_version>\n"
                + "  axolotl compile <mod_folder>\n"
                + "  axolotl help\n\n"
                + "Set MINECRAFT_DIR to use a Minecraft game directory other than the default.");
    }
}
