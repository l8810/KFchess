package game.engine;

import game.bus.EventBus;

import java.util.ArrayList;
import java.util.List;

/** Owns the move log, kept in sync purely by listening to {@link MoveAcceptedEvent}. */
final class MoveLogger {

    private final List<MoveLogEntry> moves = new ArrayList<>();

    void register(EventBus bus) {
        bus.subscribe(MoveAcceptedEvent.class, event -> moves.add(event.getEntry()));
    }

    List<MoveLogEntry> getMoves() { return moves; }
}
