package game.rules;

import game.model.Board;
import game.model.Piece;
import game.model.PieceColor;
import game.model.Position;

import java.util.HashSet;
import java.util.Set;

/**
 * Pawn: one step forward into an empty square, or one diagonal step
 * forward onto an enemy piece. A pawn still on its own starting rank may
 * instead advance two empty squares. No en passant.
 */
public final class PawnRules implements PieceRules {

    @Override
    public Set<Position> legalDestinations(Board board, Piece piece) {
        Set<Position> destinations = new HashSet<>();
        int direction = piece.getColor() == PieceColor.WHITE ? -1 : 1;
        Position from = piece.getCell();

        Position forward = new Position(from.getRow() + direction, from.getCol());
        if (board.isInBounds(forward) && board.isEmpty(forward)) {
            destinations.add(forward);

            int startingRow = startingRow(piece.getColor(), board);
            if (from.getRow() == startingRow) {
                Position doubleForward = new Position(from.getRow() + 2 * direction, from.getCol());
                if (board.isInBounds(doubleForward) && board.isEmpty(doubleForward)) {
                    destinations.add(doubleForward);
                }
            }
        }

        for (int deltaCol : new int[] {-1, 1}) {
            Position diagonal = new Position(from.getRow() + direction, from.getCol() + deltaCol);
            if (!board.isInBounds(diagonal)) continue;
            Piece occupant = board.pieceAt(diagonal);
            if (occupant != null && occupant.getColor() != piece.getColor()) destinations.add(diagonal);
        }
        return destinations;
    }

    private static int startingRow(PieceColor color, Board board) {
        return color == PieceColor.WHITE ? board.getHeight() - 2 : 1;
    }
}
