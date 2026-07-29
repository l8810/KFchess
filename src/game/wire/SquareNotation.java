package game.wire;

import game.model.Position;

/**
 * Algebraic square notation (e.g. "e2") to/from {@link Position}, parameterized by
 * board height. Mirrors the private convention {@code GameEngine.squareName} already
 * uses internally, just made public so both server and client agree on it.
 */
public final class SquareNotation {

    private SquareNotation() {}

    public static Position parse(String square, int boardHeight) {
        char fileChar = Character.toLowerCase(square.charAt(0));
        int col = fileChar - 'a';
        int rank = Character.getNumericValue(square.charAt(1));
        int row = boardHeight - rank;
        return new Position(row, col);
    }

    public static String format(Position position, int boardHeight) {
        char file = (char) ('a' + position.getCol());
        int rank = boardHeight - position.getRow();
        return "" + file + rank;
    }
}
