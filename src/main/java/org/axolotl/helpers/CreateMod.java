import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class CreateMod {
  CreateMod(String modName, String modDir, ModOptions ops){
    createDirectory(modDir);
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
  
}
public class ModOptions {
  
  ModOptions(){
    
  }
}
