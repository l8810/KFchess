package game.server.db;

/** One row of the {@code users} table. */
public final class UserRecord {

    private final String username;
    private final String passwordHash;
    private final String salt;
    private final int rating;

    public UserRecord(String username, String passwordHash, String salt, int rating) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.rating = rating;
    }

    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getSalt() { return salt; }
    public int getRating() { return rating; }
}
