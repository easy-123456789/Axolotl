import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;

public class CreateMod {
  Map<String, Object> config;
  CreateMod(String modName, String modDir, String ops){
    createDirectory("/mods/" + modDir);
    createConfigFile(Path.of("/mods/" + modDir), "axolotl.json", ops);
    config = JsonParser.parse(Path.of("/mods/" + modDir), "axolotl.json");

    
  }
  public static void createConfigFile(Path directory, String fileName, String data)
        throws IOException {
    Files.createDirectories(directory);

    Path file = directory.resolve(fileName);

    if (Files.notExists(file)) {
        Files.writeString(file, data, StandardCharsets.UTF_8);
    }
  }
  public static void createConfigFile(Path directory, String fileName)
        throws IOException {
    Files.createDirectories(directory);

    Path file = directory.resolve(fileName);
  }
  void createDirectory(String modDir){
    Path dir = Path.of(modDir);
    
    try {
        Files.createDirectories(dir);
    } catch (IOException e) {
        e.printStackTrace();
    }
  }
}
public interface Mod {
  Map<String, Object> config;
}
