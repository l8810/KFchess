package game.model;

/** Chess piece type, encoded in text notation as a single letter. */
public enum PieceKind {
    KING('K'),
    QUEEN('Q'),
    ROOK('R'),
    BISHOP('B'),
    KNIGHT('N'),
    PAWN('P');

    private final char letter;

    PieceKind(char letter) { this.letter = letter; }

    public char getLetter() { return letter; }

    public static PieceKind fromLetter(char letter) {
        for (PieceKind kind : values()) {
            if (kind.letter == letter) return kind;
        }
        throw new IllegalArgumentException("Unknown piece letter: " + letter);
    }
}
