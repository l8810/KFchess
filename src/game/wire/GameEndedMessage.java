package game.wire;

/**
 * Sent to each room participant when a game ends. {@code yourNewRating}/
 * {@code opponentNewRating} are null for viewers (who have no rating stake) and
 * for the pre-ELO stage-3 login mode.
 */
public final class GameEndedMessage extends ServerMessage {

    private final String winnerColor;
    private final String reason;
    private final Integer yourNewRating;
    private final Integer opponentNewRating;

    public GameEndedMessage(String winnerColor, String reason, Integer yourNewRating, Integer opponentNewRating) {
        super("GAME_ENDED");
        this.winnerColor = winnerColor;
        this.reason = reason;
        this.yourNewRating = yourNewRating;
        this.opponentNewRating = opponentNewRating;
    }

    public String getWinnerColor() { return winnerColor; }
    public String getReason() { return reason; }
    public Integer getYourNewRating() { return yourNewRating; }
    public Integer getOpponentNewRating() { return opponentNewRating; }
}
