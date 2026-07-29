package game.engine;

import game.model.PieceColor;

/** One completed move for the moves-log display: mover's color, simple notation, and elapsed game time. */
public final class MoveLogEntry {

    private final PieceColor color;
    private final String notation;
    private final int elapsedMillis;

    public MoveLogEntry(PieceColor color, String notation, int elapsedMillis) {
        this.color = color;
        this.notation = notation;
        this.elapsedMillis = elapsedMillis;
    }

    public PieceColor getColor() { return color; }
    public String getNotation() { return notation; }
    public int getElapsedMillis() { return elapsedMillis; }
}
