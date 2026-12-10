package org.axolotl.cli;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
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
                if (args.length != 3) throw new IllegalArgumentException("Usage: axolotl import <path_to_jar> <minecraft_version>");
                importMod(Path.of(args[1]), args[2]);
            }
            case "compile" -> {
                if (args.length != 2) throw new IllegalArgumentException("Usage: axolotl compile <mod_folder>");
                compileMod(Path.of(args[1]));
            }
            default -> throw new IllegalArgumentException("Unknown command: " + args[0] + ". Run 'axolotl help' for usage.");
        }
    }

    private static void importMod(Path source, String minecraftVersion) throws IOException {
        Path jar = source.toAbsolutePath().normalize();
        if (minecraftVersion.isBlank()) throw new IllegalArgumentException("Minecraft version must not be blank");
        if (!Files.isRegularFile(jar) || !jar.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")) {
            throw new IOException("Not a JAR file: " + jar);
        }
        try (JarFile archive = new JarFile(jar.toFile())) {
            var manifest = archive.getJarEntry("axolotl.json");
            if (manifest == null || manifest.isDirectory()) throw new IOException("This is not an Axolotl mod: missing axolotl.json in " + jar.getFileName());
            try (var input = archive.getInputStream(manifest)) {
                JsonParser.parse(new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            } catch (IllegalArgumentException exception) {
                throw new IOException("Invalid axolotl.json: " + exception.getMessage(), exception);
            }
        }
        Path modsDirectory = minecraftDirectory().resolve("mods");
        Files.createDirectories(modsDirectory);
        Path destination = modsDirectory.resolve(jar.getFileName());
        if (Files.exists(destination)) throw new IOException("A mod with this filename is already installed: " + destination);
        Files.copy(jar, destination, StandardCopyOption.COPY_ATTRIBUTES);
        System.out.println("Imported " + jar.getFileName() + " to " + destination);
        System.out.println("Minecraft version requested: " + minecraftVersion
                + " (Axolotl manifests currently do not declare version compatibility; verify it yourself.)");
    }

    private static Path minecraftDirectory() {
        String override = System.getenv("MINECRAFT_DIR");
        if (override != null && !override.isBlank()) return Path.of(override).toAbsolutePath().normalize();
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        Path home = Path.of(System.getProperty("user.home"));
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            return (appData == null || appData.isBlank() ? home : Path.of(appData)).resolve(".minecraft");
        }
        if (os.contains("mac")) return home.resolve("Library/Application Support/minecraft");
        return home.resolve(".minecraft");
    }

    /** Compiles a standard src/main/java tree with the JDK and packages classes/resources into a JAR. */
    private static void compileMod(Path folder) throws Exception {
        Path project = folder.toAbsolutePath().normalize();
        Path sourceRoot = project.resolve("src/main/java");
        if (!Files.isDirectory(sourceRoot)) throw new IOException("Mod folder must contain src/main/java: " + project);
        Path target = project.resolve("target");
        Path classes = target.resolve("classes");
        Files.createDirectories(target);
        if (Files.exists(classes)) deleteTree(classes);
        Files.createDirectories(classes);

        List<Path> sources;
        try (var paths = Files.walk(sourceRoot)) {
            sources = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .sorted().toList();
        }
        if (sources.isEmpty()) throw new IOException("No .java source files found in " + sourceRoot);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IOException("A Java 17 JDK is required to compile mods (a JRE is not enough).");

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null, java.nio.charset.StandardCharsets.UTF_8)) {
            Iterable<? extends JavaFileObject> units = manager.getJavaFileObjectsFromPaths(sources);
            List<String> options = List.of("--release", "17", "-encoding", "UTF-8", "-classpath",
                    System.getProperty("java.class.path"), "-d", classes.toString());
            boolean success = Boolean.TRUE.equals(compiler.getTask(null, manager, diagnostics, options, null, units).call());
            if (!success) {
                StringBuilder message = new StringBuilder("Java compilation failed:");
                for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
                    message.append(System.lineSeparator()).append(diagnostic);
                }
                throw new IOException(message.toString());
            }
        }

        Path resources = project.resolve("src/main/resources");
        if (Files.isDirectory(resources)) {
            try (var paths = Files.walk(resources)) {
                for (Path resource : paths.filter(Files::isRegularFile).toList()) {
                    Path relative = resources.relativize(resource);
                    Path destination = classes.resolve(relative);
                    Files.createDirectories(destination.getParent());
                    Files.copy(resource, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }

        Path output = target.resolve(project.getFileName().toString() + ".jar");
        try (OutputStream file = Files.newOutputStream(output); JarOutputStream jar = new JarOutputStream(file)) {
            try (var paths = Files.walk(classes)) {
                for (Path entry : paths.filter(Files::isRegularFile)
                        .sorted(Comparator.comparing(path -> classes.relativize(path).toString())).toList()) {
                    String name = classes.relativize(entry).toString().replace(java.io.File.separatorChar, '/');
                    jar.putNextEntry(new JarEntry(name));
                    Files.copy(entry, jar);
                    jar.closeEntry();
                }
            }
        }
        System.out.println("Compiled mod JAR: " + output);
    }

    private static void deleteTree(Path path) throws IOException {
        try (var paths = Files.walk(path)) {
            for (Path entry : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(entry);
        }
    }

    private static void printUsage() {
        System.out.println("Axolotl mod tools\n"
                + "  axolotl import <path_to_jar> <minecraft_version>\n"
                + "  axolotl compile <mod_folder>\n"
                + "  axolotl help\n\n"
                + "compile requires a Java 17 JDK. Set MINECRAFT_DIR to use a non-default game directory.");
    }
}
