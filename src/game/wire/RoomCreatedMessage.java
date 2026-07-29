package game.wire;

/** Reply to {@link CreateRoomCommand}. The creator is always seated White. */
public final class RoomCreatedMessage extends ServerMessage {

    private final String roomId;

    public RoomCreatedMessage(String roomId) {
        super("ROOM_CREATED");
        this.roomId = roomId;
    }

    public String getRoomId() { return roomId; }
}
