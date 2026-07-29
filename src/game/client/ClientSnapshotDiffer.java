package game.client;

import game.bus.EventBus;
import game.engine.GameSnapshot;
import game.engine.MoveAcceptedEvent;
import game.engine.PieceCapturedEvent;
import game.model.PieceColor;

/**
 * Lets the Layer-1 sound/animation subscribers ({@code SoundTriggerSubscriber},
 * {@code AnimationTriggerSubscriber}) run unmodified on the client, which has no
 * live Board/Piece - only {@link GameSnapshot} DTOs received over the wire. Diffs
 * consecutive snapshots and republishes the same event types {@code GameEngine}
 * would have published locally, onto the client's own {@link EventBus}.
 */
public final class ClientSnapshotDiffer {

    private GameSnapshot last;

    public void onNewSnapshot(GameSnapshot next, EventBus localBus) {
        if (last != null) {
            for (int i = last.getMoves().size(); i < next.getMoves().size(); i++) {
                localBus.publish(new MoveAcceptedEvent(next.getMoves().get(i)));
            }
            int whiteDelta = next.getWhiteScore() - last.getWhiteScore();
            if (whiteDelta > 0) localBus.publish(new PieceCapturedEvent(PieceColor.WHITE, null, whiteDelta));
            int blackDelta = next.getBlackScore() - last.getBlackScore();
            if (blackDelta > 0) localBus.publish(new PieceCapturedEvent(PieceColor.BLACK, null, blackDelta));
        }
        last = next;
    }
}
