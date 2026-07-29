package game.wire;

/** Sent once when a room's game begins (both seats filled). */
public final class GameStartedMessage extends ServerMessage {

    public GameStartedMessage() {
        super("GAME_STARTED");
    }
}
