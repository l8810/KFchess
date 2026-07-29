package game.engine;

import game.model.PieceColor;

/** Published once when a game ends (today: only via king capture). */
public final class GameEndedEvent {

    private final PieceColor winner;

    public GameEndedEvent(PieceColor winner) {
        this.winner = winner;
    }

    public PieceColor getWinner() { return winner; }
}
