package game.rules;

/** Result of {@link RuleEngine#validateMove}. {@code reason} is always present. */
public final class MoveValidation {

    public static final String OK                     = "ok";
    public static final String OUTSIDE_BOARD           = "outside_board";
    public static final String EMPTY_SOURCE            = "empty_source";
    public static final String FRIENDLY_DESTINATION    = "friendly_destination";
    public static final String ILLEGAL_PIECE_MOVE      = "illegal_piece_move";

    private final boolean valid;
    private final String reason;

    private MoveValidation(boolean valid, String reason) {
        this.valid = valid;
        this.reason = reason;
    }

    public static MoveValidation valid() { return new MoveValidation(true, OK); }
    public static MoveValidation invalid(String reason) { return new MoveValidation(false, reason); }

    public boolean isValid() { return valid; }
    public String getReason() { return reason; }
}
