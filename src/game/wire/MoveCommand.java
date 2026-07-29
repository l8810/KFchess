package game.wire;

import game.model.PieceColor;
import game.model.PieceKind;
import game.model.Position;

/**
 * A move request, parsed from the slide's bare token format ("WQe2e5" = color +
 * piece letter + from-square + to-square). {@code color}/{@code kind} are a
 * redundancy check: the server compares them against the piece it actually finds
 * at {@code from} and rejects the command if they disagree (a stale client view).
 */
public final class MoveCommand extends ClientCommand {

    private final PieceColor color;
    private final PieceKind kind;
    private final Position from;
    private final Position to;

    public MoveCommand(PieceColor color, PieceKind kind, Position from, Position to) {
        this.color = color;
        this.kind = kind;
        this.from = from;
        this.to = to;
    }

    public PieceColor getColor() { return color; }
    public PieceKind getKind() { return kind; }
    public Position getFrom() { return from; }
    public Position getTo() { return to; }
}
