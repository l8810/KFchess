package game.wire;

/** {@code JOIN_ROOM <roomId>} - joins an existing room as Black, or a Viewer if already full. */
public final class JoinRoomCommand extends ClientCommand {

    private final String roomId;

    public JoinRoomCommand(String roomId) {
        this.roomId = roomId;
    }

    public String getRoomId() { return roomId; }
}
