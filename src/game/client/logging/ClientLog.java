package game.client.logging;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * One shared, timestamped log file per client process: connect/disconnect,
 * commands sent, messages received (excluding per-tick snapshots), login
 * attempts, errors. Named by process id since multiple clients may run
 * concurrently on the same machine during local testing.
 */
public final class ClientLog {

    public static final Logger LOGGER = Logger.getLogger("kfchess.client");

    static {
        try {
            Files.createDirectories(Paths.get("logs"));
            long pid = ProcessHandle.current().pid();
            FileHandler handler = new FileHandler("logs/client-" + pid + ".log", 5_000_000, 3, true);
            handler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(handler);
            LOGGER.setLevel(Level.ALL);
            LOGGER.setUseParentHandlers(false);
        } catch (IOException e) {
            throw new IllegalStateException("Could not open client log file", e);
        }
    }

    private ClientLog() {}
}
