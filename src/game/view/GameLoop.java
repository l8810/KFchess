package game.view;

import game.engine.GameEngine;

import javax.swing.Timer;

/** Advances simulated time on a fixed tick and asks for a repaint. The only clock source in the UI. */
public final class GameLoop {

    private static final int TICK_MS = 30;

    private final Timer timer;

    public GameLoop(GameEngine engine, Runnable onTick) {
        this.timer = new Timer(TICK_MS, e -> {
            engine.wait(TICK_MS);
            onTick.run();
        });
    }

    public void start() {
        timer.start();
    }
}
