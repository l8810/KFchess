package game.wire;

/** Reply to {@link LoginCommand}/{@link RegisterCommand}. */
public final class LoginResultMessage extends ServerMessage {

    private final boolean success;
    private final String reason;
    private final String username;
    private final int rating;

    public LoginResultMessage(boolean success, String reason, String username, int rating) {
        super("LOGIN_RESULT");
        this.success = success;
        this.reason = reason;
        this.username = username;
        this.rating = rating;
    }

    public boolean isSuccess() { return success; }
    public String getReason() { return reason; }
    public String getUsername() { return username; }
    public int getRating() { return rating; }
}
