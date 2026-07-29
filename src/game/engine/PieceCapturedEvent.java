package game.engine;

import game.model.PieceColor;
import game.model.PieceKind;

/**
 * Published whenever an arriving piece captures another. {@code capturedKind} is
 * nullable: client-synthesized events (built by {@code ClientSnapshotDiffer} from a
 * score delta, with no board to inspect) don't know which kind was captured.
 */
public final class PieceCapturedEvent {

    private final PieceColor capturingColor;
    private final PieceKind capturedKind;
    private final int valueGained;

    public PieceCapturedEvent(PieceColor capturingColor, PieceKind capturedKind, int valueGained) {
        this.capturingColor = capturingColor;
        this.capturedKind = capturedKind;
        this.valueGained = valueGained;
    }

    public PieceColor getCapturingColor() { return capturingColor; }
    public PieceKind getCapturedKind() { return capturedKind; }
    public int getValueGained() { return valueGained; }
}
