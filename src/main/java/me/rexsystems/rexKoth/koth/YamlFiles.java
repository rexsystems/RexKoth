package me.rexsystems.rexKoth.koth;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class YamlFiles {

    private YamlFiles() {
    }

    /**
     * Writes to a temp file first, then replaces the old file, so a crash never leaves half a file.
     */
    static void write(File file, YamlConfiguration yaml) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Could not create " + parent);
        }
        Path temp = new File(parent, file.getName() + ".tmp").toPath();
        Files.writeString(temp, yaml.saveToString(), StandardCharsets.UTF_8);
        try {
            Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFailed) {
            Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
