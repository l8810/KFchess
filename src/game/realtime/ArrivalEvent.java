package game.realtime;

import game.model.Piece;

/** Reports the outcome of a piece arriving at its destination. */
public final class ArrivalEvent {

    private final Piece movedPiece;
    private final Piece capturedPiece;
    private final boolean kingCaptured;

    public ArrivalEvent(Piece movedPiece, Piece capturedPiece, boolean kingCaptured) {
        this.movedPiece = movedPiece;
        this.capturedPiece = capturedPiece;
        this.kingCaptured = kingCaptured;
    }

    public Piece getMovedPiece() { return movedPiece; }
    public Piece getCapturedPiece() { return capturedPiece; }
    public boolean isKingCaptured() { return kingCaptured; }
}
