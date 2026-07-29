package game.server.logging;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * One shared, timestamped log file for all server-side activity: connects,
 * disconnects, auth attempts (never the raw password), commands in, room
 * lifecycle, matchmaking, game start/end, disconnect countdowns, errors.
 * Deliberately does not log the high-frequency per-tick SnapshotMessage
 * broadcasts - that would drown out everything else in the file.
 */
public final class ServerLog {

    public static final Logger LOGGER = Logger.getLogger("kfchess.server");

    static {
        try {
            Files.createDirectories(Paths.get("logs"));
            FileHandler handler = new FileHandler("logs/server.log", 5_000_000, 3, true);
            handler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(handler);
            LOGGER.setLevel(Level.ALL);
            LOGGER.setUseParentHandlers(false);
        } catch (IOException e) {
            throw new IllegalStateException("Could not open logs/server.log", e);
        }
    }

    private ServerLog() {}
}
