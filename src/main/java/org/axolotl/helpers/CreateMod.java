package org.axolotl.helpers;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Utilities for creating an Axolotl mod project and its manifest. */
public final class CreateMod {
    private CreateMod() {}

    /** Creates the directory if it does not already exist. */
    public static Path createDirectory(Path directory) throws IOException {
        return Files.createDirectories(directory);
    }

    /** Creates a UTF-8 file without replacing an existing file. */
    public static Path createConfigFile(Path directory, String fileName, String data) throws IOException {
        Files.createDirectories(directory);
        Path file = directory.resolve(fileName).normalize();
        if (!file.getParent().equals(directory.normalize())) {
            throw new IllegalArgumentException("File name must not escape the target directory");
        }
        return Files.writeString(file, data, StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE_NEW);
    }

    /** Creates an empty UTF-8 file without replacing an existing file. */
    public static Path createConfigFile(Path directory, String fileName) throws IOException {
        return createConfigFile(directory, fileName, "");
    }
}
