package game.engine;

/** Published whenever a move is accepted and recorded in the move log. */
public final class MoveAcceptedEvent {

    private final MoveLogEntry entry;

    public MoveAcceptedEvent(MoveLogEntry entry) {
        this.entry = entry;
    }

    public MoveLogEntry getEntry() { return entry; }
}
