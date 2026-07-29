package game.server.auth;

/** Outcome of {@link AuthService#login} / {@link AuthService#register}. */
public final class AuthResult {

    private final boolean success;
    private final String reason;
    private final String username;
    private final int rating;

    private AuthResult(boolean success, String reason, String username, int rating) {
        this.success = success;
        this.reason = reason;
        this.username = username;
        this.rating = rating;
    }

    public static AuthResult success(String username, int rating) { return new AuthResult(true, null, username, rating); }
    public static AuthResult failure(String reason) { return new AuthResult(false, reason, null, 0); }

    public boolean isSuccess() { return success; }
    public String getReason() { return reason; }
    public String getUsername() { return username; }
    public int getRating() { return rating; }
}
