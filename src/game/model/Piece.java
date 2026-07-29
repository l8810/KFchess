package game.model;

/**
 * A chess piece. Knows nothing about the renderer, pixels, mouse clicks,
 * or text-test syntax. {@code cell} and {@code state} are mutated only by
 * {@link Board} (on placement/capture) and RealTimeArbiter (on arrival).
 */
public final class Piece {

    private final String id;
    private final PieceColor color;
    private PieceKind kind;
    private Position cell;
    private PieceState state;

    public Piece(String id, PieceColor color, PieceKind kind, Position cell) {
        this.id = id;
        this.color = color;
        this.kind = kind;
        this.cell = cell;
        this.state = PieceState.IDLE;
    }

    public String getId() { return id; }
    public PieceColor getColor() { return color; }
    public PieceKind getKind() { return kind; }
    public Position getCell() { return cell; }
    public PieceState getState() { return state; }

    public void setCell(Position cell) { this.cell = cell; }
    public void setState(PieceState state) { this.state = state; }

    /** Changes this piece's kind, e.g. pawn promotion. */
    public void setKind(PieceKind kind) { this.kind = kind; }

    /** Two-character text notation, e.g. "wR" for a white rook. */
    public String token() {
        return "" + color.getPrefix() + kind.getLetter();
    }
}
