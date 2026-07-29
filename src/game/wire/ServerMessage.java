package game.wire;

/**
 * Marker base type for every message the server pushes to a client. Each subtype
 * sets {@code type} to its own class's simple name in its constructor - Gson
 * serializes it as an ordinary field, and {@link MessageCodec#readType} reads it
 * back to pick the right class to deserialize into.
 */
public abstract class ServerMessage {

    private final String type;

    protected ServerMessage(String type) {
        this.type = type;
    }

    public String getType() { return type; }
}
