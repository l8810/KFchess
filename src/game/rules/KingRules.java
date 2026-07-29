package game.rules;

import game.model.Board;
import game.model.Piece;
import game.model.Position;

import java.util.HashSet;
import java.util.Set;

/** One square in any direction. */
public final class KingRules implements PieceRules {

    private static final int[][] OFFSETS = {
        {-1, -1}, {-1, 0}, {-1, 1},
        {0, -1},           {0, 1},
        {1, -1},  {1, 0},  {1, 1}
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
