package game.wire;

/** Sent when the matchmaking wait times out (60s) without finding an opponent. */
public final class NoMatchMessage extends ServerMessage {

    private final String reason;

    public NoMatchMessage(String reason) {
        super("NO_MATCH");
        this.reason = reason;
    }

    public String getReason() { return reason; }
}
