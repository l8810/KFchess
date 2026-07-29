package game.rules;

import game.model.Board;
import game.model.Piece;
import game.model.Position;

import java.util.HashSet;
import java.util.Set;

/** Shared sliding-path scan used by rook, bishop, and queen movement. */
final class SlidingRules {

    private SlidingRules() {}

    static Set<Position> slide(Board board, Piece piece, int[][] directions) {
        Set<Position> destinations = new HashSet<>();
        Position from = piece.getCell();
        for (int[] direction : directions) {
            int row = from.getRow() + direction[0];
            int col = from.getCol() + direction[1];
            Position pos = new Position(row, col);
            while (board.isInBounds(pos)) {
                Piece occupant = board.pieceAt(pos);
                if (occupant == null) {
                    destinations.add(pos);
                } else {
                    if (occupant.getColor() != piece.getColor()) destinations.add(pos);
                    break;
                }
                row += direction[0];
                col += direction[1];
                pos = new Position(row, col);
            }
        }
        return destinations;
    }
}
