package game.engine;

import game.bus.EventBus;
import game.model.PieceColor;

/** Owns game-over/winner state, kept in sync purely by listening to {@link GameEndedEvent}. */
final class GameStatusTracker {

    private boolean gameOver = false;
    private PieceColor winner = null;

    void register(EventBus bus) {
        bus.subscribe(GameEndedEvent.class, event -> {
            gameOver = true;
            winner = event.getWinner();
        });
    }

    boolean isGameOver() { return gameOver; }
    PieceColor getWinner() { return winner; }
}
