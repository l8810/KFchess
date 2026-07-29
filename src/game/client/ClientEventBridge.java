package game.client;

import game.bus.EventBus;
import game.engine.GameEndedEvent;
import game.engine.GameStartedEvent;
import game.model.PieceColor;
import game.wire.GameEndedMessage;
import game.wire.GameStartedMessage;
import game.wire.ServerMessage;

/** Translates the server messages that mean "game started"/"game ended" into the Layer-1 event types. */
public final class ClientEventBridge {

    private final EventBus localBus;

    public ClientEventBridge(EventBus localBus) {
        this.localBus = localBus;
    }

    public void onMessage(ServerMessage message) {
        if (message instanceof GameStartedMessage) {
            localBus.publish(new GameStartedEvent());
        } else if (message instanceof GameEndedMessage endedMessage) {
            PieceColor winner = endedMessage.getWinnerColor() == null
                ? null : PieceColor.valueOf(endedMessage.getWinnerColor());
            localBus.publish(new GameEndedEvent(winner));
        }
    }
}
