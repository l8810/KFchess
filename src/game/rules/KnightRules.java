package game.rules;

import game.model.Board;
import game.model.Piece;
import game.model.Position;

import java.util.HashSet;
import java.util.Set;

/** L-shaped jumps, ignoring blockers along the way. */
public final class KnightRules implements PieceRules {

    private static final int[][] OFFSETS = {
        {-2, -1}, {-2, 1}, {-1, -2}, {-1, 2},
        {1, -2}, {1, 2}, {2, -1}, {2, 1}
    };

    @Override
    public Set<Position> legalDestinations(Board board, Piece piece) {
        Set<Position> destinations = new HashSet<>();
        Position from = piece.getCell();
        for (int[] offset : OFFSETS) {
            Position pos = new Position(from.getRow() + offset[0], from.getCol() + offset[1]);
            if (!board.isInBounds(pos)) continue;
            Piece occupant = board.pieceAt(pos);
            if (occupant == null || occupant.getColor() != piece.getColor()) destinations.add(pos);
        }
        return destinations;
    }
}
