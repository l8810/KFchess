package game.wire;

/** {@code CREATE_ROOM <name>} - creates a new room, sender becomes White. */
public final class CreateRoomCommand extends ClientCommand {

    private final String name;

    public CreateRoomCommand(String name) {
        this.name = name;
    }

    public String getName() { return name; }
}
