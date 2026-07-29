package game.wire;

/** Reply to {@link JoinRoomCommand}. {@code role} is one of WHITE/BLACK/VIEWER. */
public final class RoomJoinedMessage extends ServerMessage {

    private final String roomId;
    private final String role;

    public RoomJoinedMessage(String roomId, String role) {
        super("ROOM_JOINED");
        this.roomId = roomId;
        this.role = role;
    }

    public String getRoomId() { return roomId; }
    public String getRole() { return role; }
}
