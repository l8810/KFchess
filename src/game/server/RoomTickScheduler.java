package game.server;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * One shared scheduler for the whole JVM, hosting every recurring server-side
 * task: each active room's 30ms tick, {@code MatchmakingQueue}'s ~1s scan, and
 * each in-progress disconnect's 1s countdown. A dedicated OS thread per room
 * would be wasteful at bootcamp scale (a room is idle ~970ms out of every
 * 1000ms); a single loop iterating every room serially would couple one room's
 * tick latency to the total room count. A shared pool with one task per
 * recurring job gives independence without manual thread bookkeeping.
 */
public final class RoomTickScheduler {

    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(4);

    public ScheduledFuture<?> scheduleAtFixedRate(Runnable task, long initialDelayMs, long periodMs) {
        return executor.scheduleAtFixedRate(task, initialDelayMs, periodMs, TimeUnit.MILLISECONDS);
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}
