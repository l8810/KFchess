package game.engine;

/**
 * Result of {@link GameEngine#requestMove}/{@link GameEngine#requestJump}. {@code reason}
 * is always present: "ok" for an accepted move/jump; "game_over" or "motion_in_progress"
 * (the piece itself isn't idle - already moving, jumping, or resting) for
 * application-level rejection; otherwise the reason copied from {@link game.rules.MoveValidation}.
 */
public final class MoveResult {

    public static final String OK                  = "ok";
    public static final String GAME_OVER           = "game_over";
    public static final String MOTION_IN_PROGRESS  = "motion_in_progress";

    private final boolean accepted;
    private final String reason;

    private MoveResult(boolean accepted, String reason) {
        this.accepted = accepted;
        this.reason = reason;
    }

    public static MoveResult accepted() { return new MoveResult(true, OK); }
    public static MoveResult rejected(String reason) { return new MoveResult(false, reason); }

    public boolean isAccepted() { return accepted; }
    public String getReason() { return reason; }

    @Override
    public String toString() {
        return "MoveResult{accepted=" + accepted + ", reason='" + reason + "'}";
    }
}
