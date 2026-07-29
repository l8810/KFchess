package game.wire;

import game.engine.GameSnapshot;

/** Pushed on every server tick (and immediately after an accepted move): the full board state. */
public final class SnapshotMessage extends ServerMessage {

    private final GameSnapshot snapshot;

    public SnapshotMessage(GameSnapshot snapshot) {
        super("SNAPSHOT");
        this.snapshot = snapshot;
    }

    public GameSnapshot getSnapshot() { return snapshot; }
}
