package game.io;

import game.model.Board;
import game.model.Piece;
import game.model.PieceColor;
import game.model.PieceKind;
import game.model.Position;

import java.util.List;

/**
 * Parses text board notation into a {@link Board}. Board width and height
 * are inferred from the text; every row must have the same number of cells.
 */
public final class BoardParser {

    private static final String EMPTY_TOKEN = ".";

    private BoardParser() {}

    public static Board parse(List<String> lines) {
        if (lines.isEmpty())
            throw new BoardParseException(BoardParseException.Code.EMPTY_BOARD, "Board text must not be empty");

        int width = -1;
        String[][] grid = new String[lines.size()][];
        for (int row = 0; row < lines.size(); row++) {
            String[] tokens = lines.get(row).trim().split("\\s+");
            if (width == -1) {
                width = tokens.length;
            } else if (tokens.length != width) {
                throw new BoardParseException(BoardParseException.Code.ROW_WIDTH_MISMATCH,
                    "Inconsistent row length at row " + row + ": expected " + width + " cells, got " + tokens.length);
            }
            grid[row] = tokens;
        }

        Board board = new Board(width, lines.size());
        int idCounter = 0;
        for (int row = 0; row < grid.length; row++) {
            for (int col = 0; col < width; col++) {
                String token = grid[row][col];
                if (EMPTY_TOKEN.equals(token)) continue;
                board.addPiece(new Piece("p" + (idCounter++), parseColor(token), parseKind(token), new Position(row, col)));
            }
        }
        return board;
    }

    private static PieceColor parseColor(String token) {
        if (token.length() != 2) throw unknownToken(token);
        try {
            return PieceColor.fromPrefix(token.charAt(0));
        } catch (IllegalArgumentException e) {
            throw unknownToken(token);
        }
    }

    private static PieceKind parseKind(String token) {
        try {
            return PieceKind.fromLetter(token.charAt(1));
        } catch (IllegalArgumentException e) {
            throw unknownToken(token);
        }
    }

    private static BoardParseException unknownToken(String token) {
        return new BoardParseException(BoardParseException.Code.UNKNOWN_TOKEN, "Invalid piece token '" + token + "'");
    }
}
