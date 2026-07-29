package game.wire;

/** Sent to both players when {@code MatchmakingQueue} pairs them up. */
public final class MatchFoundMessage extends ServerMessage {

    private final String roomId;
    private final String color;
    private final String opponentUsername;
    private final int opponentRating;

    public MatchFoundMessage(String roomId, String color, String opponentUsername, int opponentRating) {
        super("MATCH_FOUND");
        this.roomId = roomId;
        this.color = color;
        this.opponentUsername = opponentUsername;
        this.opponentRating = opponentRating;
    }

    public String getRoomId() { return roomId; }
    public String getColor() { return color; }
    public String getOpponentUsername() { return opponentUsername; }
    public int getOpponentRating() { return opponentRating; }
}
