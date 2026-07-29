package game.wire;

/** Sent only to the connection whose command was rejected (e.g. by {@code Room.authorize}). */
public final class ErrorMessage extends ServerMessage {

    private final String reason;

    public ErrorMessage(String reason) {
        super("ERROR");
        this.reason = reason;
    }

    public String getReason() { return reason; }
}
