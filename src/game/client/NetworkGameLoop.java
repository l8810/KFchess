package game.client;

import javax.swing.Timer;

/**
 * Client-side counterpart to {@code game.view.GameLoop}: repaints on the same 30ms
 * cadence, but never calls {@code engine.wait(...)} - there is no local engine here,
 * time only advances on the server, which pushes a fresh snapshot every tick.
 */
public final class NetworkGameLoop {

    private static final int TICK_MS = 30;

    private final Timer timer;

    public NetworkGameLoop(Runnable onTick) {
        this.timer = new Timer(TICK_MS, e -> onTick.run());
    }

    public void start() { timer.start(); }
    public void stop() { timer.stop(); }
}
