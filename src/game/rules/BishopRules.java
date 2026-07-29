package game.rules;

import game.model.Board;
import game.model.Piece;
import game.model.Position;

import java.util.Set;

/** Diagonal sliding until blocked. */
public final class BishopRules implements PieceRules {

    private static final int[][] DIRECTIONS = { {-1, -1}, {-1, 1}, {1, -1}, {1, 1} };

    @Override
    public Set<Position> legalDestinations(Board board, Piece piece) {
        return SlidingRules.slide(board, piece, DIRECTIONS);
    }
}
