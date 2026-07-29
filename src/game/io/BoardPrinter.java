package game.io;

import game.model.Board;
import game.model.Piece;
import game.model.Position;

/** Produces the logical board-occupancy text used by {@code print board}. */
public final class BoardPrinter {

    private static final String EMPTY_TOKEN = ".";

    private BoardPrinter() {}

    public static String print(Board board) {
        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < board.getHeight(); row++) {
            for (int col = 0; col < board.getWidth(); col++) {
                if (col > 0) sb.append(' ');
                Piece piece = board.pieceAt(new Position(row, col));
                sb.append(piece == null ? EMPTY_TOKEN : piece.token());
            }
            if (row < board.getHeight() - 1) sb.append('\n');
        }
        return sb.toString();
    }
}
