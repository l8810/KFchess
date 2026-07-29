package game.wire;

/** A line {@link CommandParser} could not parse. Never thrown as an exception - always returned. */
public final class UnknownCommand extends ClientCommand {

    private final String raw;
    private final String reason;

    public UnknownCommand(String raw, String reason) {
        this.raw = raw;
        this.reason = reason;
    }

    public String getRaw() { return raw; }
    public String getReason() { return reason; }
}
