package game.rules;

import game.model.Board;
import game.model.Piece;
import game.model.Position;

/**
 * Read-only legality validation for a requested move. Never mutates the
 * board, starts motions, interprets clicks, or knows about game-over state.
 */
public final class RuleEngine {

    private final PieceRuleRegistry registry;

    public RuleEngine(PieceRuleRegistry registry) {
        this.registry = registry;
    }

    public MoveValidation validateMove(Board board, Position source, Position destination) {
        if (!board.isInBounds(source) || !board.isInBounds(destination))
            return MoveValidation.invalid(MoveValidation.OUTSIDE_BOARD);

        Piece piece = board.pieceAt(source);
        if (piece == null)
            return MoveValidation.invalid(MoveValidation.EMPTY_SOURCE);

        Piece target = board.pieceAt(destination);
        if (target != null && target.getColor() == piece.getColor())
            return MoveValidation.invalid(MoveValidation.FRIENDLY_DESTINATION);

        PieceRules rules = registry.getRules(piece.getKind());
        if (rules == null || !rules.legalDestinations(board, piece).contains(destination))
            return MoveValidation.invalid(MoveValidation.ILLEGAL_PIECE_MOVE);

        return MoveValidation.valid();
    }
}
