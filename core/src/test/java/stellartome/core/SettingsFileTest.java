package stellartome.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsFileTest {
    @TempDir
    Path folder;

    @Test
    void writesDefaultsAndReadsChangesBack() throws Exception {
        Path file = folder.resolve("config/stellartome.cfg");
        SettingsFile.loadAndSave(file);
        String text = Files.readString(file);
        assertTrue(text.contains("revertOnDrop = true"), text);
        String wiki = TomeSettings.modWikiUrl;
        try {
            TomeSettings.modAliases = new String[] {"a=b", "c=d"};
            Files.delete(file);
            SettingsFile.loadAndSave(file);
            TomeSettings.modAliases = new String[0];
            Files.writeString(file, Files.readString(file).replace("revertOnDrop = true", "revertOnDrop = false"));
            SettingsFile.loadAndSave(file);
            assertFalse(TomeSettings.revertOnDrop);
            assertArrayEquals(new String[] {"a=b", "c=d"}, TomeSettings.modAliases);
            assertEquals(wiki, TomeSettings.modWikiUrl);
        } finally {
            TomeSettings.revertOnDrop = true;
            TomeSettings.modAliases = new String[0];
        }
    }
}
