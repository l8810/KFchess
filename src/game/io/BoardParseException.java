package game.io;

/** Thrown by {@link BoardParser#parse} for malformed board text. Carries a stable, machine-readable code. */
public final class BoardParseException extends IllegalArgumentException {

    public enum Code { EMPTY_BOARD, ROW_WIDTH_MISMATCH, UNKNOWN_TOKEN }

    private final Code code;

    public BoardParseException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public Code getCode() { return code; }
}
