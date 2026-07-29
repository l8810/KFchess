package game.server;

import game.model.PieceColor;
import game.wire.OpponentDisconnectedMessage;

import java.util.concurrent.ScheduledFuture;

/**
 * Counts 20 seconds down after a seated player disconnects, broadcasting the
 * remaining time once per second to the room's other participants; auto-resigns
 * the disconnected player if they don't reconnect in time. Runs on the same
 * shared {@link RoomTickScheduler} as room ticks and matchmaking - one more
 * lightweight recurring task, no dedicated thread.
 */
final class DisconnectResignTimer {

    private static final int COUNTDOWN_SECONDS = 20;

    private final RoomTickScheduler scheduler;
    private ScheduledFuture<?> task;
    private int remaining;

    DisconnectResignTimer(RoomTickScheduler scheduler) {
        this.scheduler = scheduler;
    }

    void start(Room room, PieceColor disconnectedColor) {
        remaining = COUNTDOWN_SECONDS;
        task = scheduler.scheduleAtFixedRate(() -> tick(room, disconnectedColor), 1000, 1000);
    }

    private void tick(Room room, PieceColor disconnectedColor) {
        remaining--;
        room.broadcastToOthers(disconnectedColor, new OpponentDisconnectedMessage(Math.max(remaining, 0)));
        if (remaining <= 0) {
            cancel();
            room.autoResign(disconnectedColor);
        }
    }

    void cancel() {
        if (task != null) task.cancel(false);
    }
}
