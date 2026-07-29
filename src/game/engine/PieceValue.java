package game.engine;

import game.model.PieceKind;

/** Standard chess piece values, used for the "score = cost of captured pieces" display. */
final class PieceValue {

    private PieceValue() {}

    static int of(PieceKind kind) {
        switch (kind) {
            case PAWN: return 1;
            case KNIGHT: return 3;
            case BISHOP: return 3;
            case ROOK: return 5;
            case QUEEN: return 9;
            case KING: return 0; // never scored - a king "capture" ends the game instead
            default: throw new IllegalArgumentException("Unknown piece kind: " + kind);
        }
    }
}
