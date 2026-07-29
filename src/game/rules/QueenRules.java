package game.rules;

import game.model.Board;
import game.model.Piece;
import game.model.Position;

import java.util.Set;

/** Rook movement plus bishop movement. */
public final class QueenRules implements PieceRules {

    private static final int[][] DIRECTIONS = {
        {-1, 0}, {1, 0}, {0, -1}, {0, 1},
        {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    @Override
    public Set<Position> legalDestinations(Board board, Piece piece) {
        return SlidingRules.slide(board, piece, DIRECTIONS);
    }
}
