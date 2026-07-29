package game.wire;

/** {@code REGISTER <username> <password>} - creates a new account. */
public final class RegisterCommand extends ClientCommand {

    private final String username;
    private final String password;

    public RegisterCommand(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
}
