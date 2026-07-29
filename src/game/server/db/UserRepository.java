package game.server.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** CRUD for the {@code users}/{@code games} tables, backed by a {@link Database}. */
public final class UserRepository {

    private final Database database;

    public UserRepository(Database database) {
        this.database = database;
    }

    public Optional<UserRecord> findByUsername(String username) {
        String sql = "SELECT username, password_hash, salt, rating FROM users WHERE username = ?";
        try (Connection conn = database.connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new UserRecord(
                    rs.getString("username"), rs.getString("password_hash"), rs.getString("salt"), rs.getInt("rating")));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to query user " + username, e);
        }
    }

    public UserRecord createUser(String username, String passwordHash, String salt) {
        String sql = "INSERT INTO users (username, password_hash, salt) VALUES (?, ?, ?)";
        try (Connection conn = database.connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, passwordHash);
            stmt.setString(3, salt);
            stmt.executeUpdate();
            return new UserRecord(username, passwordHash, salt, 1200);
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to create user " + username, e);
        }
    }

    public void updateRating(String username, int newRating) {
        String sql = "UPDATE users SET rating = ? WHERE username = ?";
        try (Connection conn = database.connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, newRating);
            stmt.setString(2, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to update rating for " + username, e);
        }
    }

    public void recordGame(String roomId, String whiteUsername, String blackUsername, String winnerUsername,
                            String endReason, int whiteRatingBefore, int blackRatingBefore,
                            int whiteRatingAfter, int blackRatingAfter) {
        String sql = """
            INSERT INTO games (room_id, white_username, black_username, winner_username, end_reason,
                                white_rating_before, black_rating_before, white_rating_after, black_rating_after)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = database.connect(); PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, roomId);
            stmt.setString(2, whiteUsername);
            stmt.setString(3, blackUsername);
            stmt.setString(4, winnerUsername);
            stmt.setString(5, endReason);
            stmt.setInt(6, whiteRatingBefore);
            stmt.setInt(7, blackRatingBefore);
            stmt.setInt(8, whiteRatingAfter);
            stmt.setInt(9, blackRatingAfter);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to record game for room " + roomId, e);
        }
    }
}
