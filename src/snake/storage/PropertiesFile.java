package snake.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

final class PropertiesFile {
    private static final Path DATA_DIR = Paths.get(System.getProperty("user.home"), ".snake");

    private final Path path;
    private final String comment;

    PropertiesFile(String name, String comment) {
        this.path = DATA_DIR.resolve(name);
        this.comment = comment;
    }

    /** Does nothing if the file does not exist. */
    void load(Properties into) throws IOException {
        if (!Files.exists(path)) return;
        try (InputStream in = Files.newInputStream(path)) {
            into.load(in);
        }
    }

    void save(Properties p) {
        try {
            Files.createDirectories(path.getParent());
            try (OutputStream out = Files.newOutputStream(path)) {
                p.store(out, comment);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    static int getInt(Properties p, String key, int fallback) {
        try {
            return Integer.parseInt(p.getProperty(key, "").trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
