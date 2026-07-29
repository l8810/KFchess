package game.engine;

import game.bus.EventBus;
import game.model.PieceColor;

/** Owns white/black score, kept in sync purely by listening to {@link PieceCapturedEvent}. */
final class ScoreTracker {

    private int whiteScore = 0;
    private int blackScore = 0;

    void register(EventBus bus) {
        bus.subscribe(PieceCapturedEvent.class, this::onCaptured);
    }

    private void onCaptured(PieceCapturedEvent event) {
        if (event.getCapturingColor() == PieceColor.WHITE) whiteScore += event.getValueGained();
        else blackScore += event.getValueGained();
    }

    int getWhiteScore() { return whiteScore; }
    int getBlackScore() { return blackScore; }
}
