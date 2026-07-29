package game.server.db;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * One SQLite database file. Uses connection-per-operation (each {@link #connect}
 * call opens a fresh {@link Connection}, meant to be used in try-with-resources) -
 * simpler and safer than sharing one long-lived connection across threads, and
 * plenty fast at this project's scale.
 */
public final class Database {

    public static final String DEFAULT_PATH = "data/kfchess.db";

    private final String jdbcUrl;
    private final Path filePath;

    public Database(String path) {
        this.filePath = Paths.get(path);
        this.jdbcUrl = "jdbc:sqlite:" + path;
    }

    /** Creates the containing directory and both tables if they don't already exist. Idempotent. */
    public void init() {
        try {
            Path parent = filePath.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create data directory for " + filePath, e);
        }
        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS users (
                    id            INTEGER PRIMARY KEY AUTOINCREMENT,
                    username      TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    salt          TEXT NOT NULL,
                    rating        INTEGER NOT NULL DEFAULT 1200,
                    created_at    TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ','now'))
                )
                """);
            stmt.execute("""
                CREATE TABLE IF NOT EXISTS games (
                    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
                    room_id             TEXT NOT NULL,
                    white_username      TEXT NOT NULL,
                    black_username      TEXT NOT NULL,
                    winner_username     TEXT,
                    end_reason          TEXT NOT NULL,
                    white_rating_before INTEGER NOT NULL,
                    black_rating_before INTEGER NOT NULL,
                    white_rating_after  INTEGER NOT NULL,
                    black_rating_after  INTEGER NOT NULL,
                    ended_at            TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ','now'))
                )
                """);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not initialize database at " + filePath, e);
        }
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }
}
