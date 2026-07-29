package game.wire;

import game.model.PieceColor;
import game.model.PieceKind;
import game.model.Position;

/**
 * A jump-in-place request, parsed from the bare 4-character token format
 * ("WQe2" = color + piece letter + square). {@code color}/{@code kind} are a
 * redundancy check, same spirit as {@link MoveCommand}.
 */
public final class JumpCommand extends ClientCommand {

    private final PieceColor color;
    private final PieceKind kind;
    private final Position at;

    public JumpCommand(PieceColor color, PieceKind kind, Position at) {
        this.color = color;
        this.kind = kind;
        this.at = at;
    }

    public PieceColor getColor() { return color; }
    public PieceKind getKind() { return kind; }
    public Position getAt() { return at; }
}
