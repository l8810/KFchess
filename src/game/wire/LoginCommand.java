package game.wire;

/** {@code LOGIN <username>} (stage 1) or {@code LOGIN <username> <password>} (stage 2+). */
public final class LoginCommand extends ClientCommand {

    private final String username;
    private final String password;

    public LoginCommand(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() { return username; }

    /** Null for a stage-1 username-only login. */
    public String getPassword() { return password; }
}
