package game.wire;

/** Broadcast once per second while a seated player is disconnected, counting down to auto-resign. */
public final class OpponentDisconnectedMessage extends ServerMessage {

    private final int secondsLeft;

    public OpponentDisconnectedMessage(int secondsLeft) {
        super("OPPONENT_DISCONNECTED");
        this.secondsLeft = secondsLeft;
    }

    public int getSecondsLeft() { return secondsLeft; }
}
