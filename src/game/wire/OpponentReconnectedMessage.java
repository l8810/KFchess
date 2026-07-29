package game.wire;

/** Sent when a disconnected seated player reconnects before the auto-resign countdown elapses. */
public final class OpponentReconnectedMessage extends ServerMessage {

    public OpponentReconnectedMessage() {
        super("OPPONENT_RECONNECTED");
    }
}
