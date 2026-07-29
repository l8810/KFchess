package game.rules;

import game.model.PieceKind;

import java.util.EnumMap;
import java.util.Map;

/** Maps each {@link PieceKind} to its {@link PieceRules} implementation. */
public final class PieceRuleRegistry {

    private final Map<PieceKind, PieceRules> rules = new EnumMap<>(PieceKind.class);

    public void register(PieceKind kind, PieceRules pieceRules) {
        rules.put(kind, pieceRules);
    }

    public PieceRules getRules(PieceKind kind) {
        return rules.get(kind);
    }

    /** Registry pre-loaded with the six standard chess piece rules. */
    public static PieceRuleRegistry standard() {
        PieceRuleRegistry registry = new PieceRuleRegistry();
        registry.register(PieceKind.ROOK, new RookRules());
        registry.register(PieceKind.BISHOP, new BishopRules());
        registry.register(PieceKind.QUEEN, new QueenRules());
        registry.register(PieceKind.KNIGHT, new KnightRules());
        registry.register(PieceKind.KING, new KingRules());
        registry.register(PieceKind.PAWN, new PawnRules());
        return registry;
    }
}
