package game.model;

/** Piece color, encoded in text notation as a one-letter prefix (w/b). */
public enum PieceColor {
    WHITE('w'),
    BLACK('b');

    private final char prefix;

    PieceColor(char prefix) { this.prefix = prefix; }

    public char getPrefix() { return prefix; }

    public static PieceColor fromPrefix(char prefix) {
        for (PieceColor color : values()) {
            if (color.prefix == prefix) return color;
        }
        throw new IllegalArgumentException("Unknown piece color prefix: " + prefix);
    }
}
