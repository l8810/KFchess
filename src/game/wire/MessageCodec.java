package game.wire;

import com.google.gson.Gson;
import com.google.gson.JsonParser;

/** Thin Gson wrapper shared by server and client so both sides encode/decode {@link ServerMessage}s identically. */
public final class MessageCodec {

    private static final Gson GSON = new Gson();

    private MessageCodec() {}

    public static String encode(ServerMessage message) {
        return GSON.toJson(message);
    }

    /** Peeks the {@code type} discriminator without committing to a class - lets a dispatcher pick one. */
    public static String readType(String json) {
        return JsonParser.parseString(json).getAsJsonObject().get("type").getAsString();
    }

    public static <T extends ServerMessage> T decode(String json, Class<T> clazz) {
        return GSON.fromJson(json, clazz);
    }

    /** Decodes into the concrete subtype matching the {@code type} discriminator. */
    public static ServerMessage decodeAny(String json) {
        String type = readType(json);
        switch (type) {
            case "SNAPSHOT": return decode(json, SnapshotMessage.class);
            case "LOGIN_RESULT": return decode(json, LoginResultMessage.class);
            case "MATCH_FOUND": return decode(json, MatchFoundMessage.class);
            case "NO_MATCH": return decode(json, NoMatchMessage.class);
            case "ROOM_CREATED": return decode(json, RoomCreatedMessage.class);
            case "ROOM_JOINED": return decode(json, RoomJoinedMessage.class);
            case "GAME_STARTED": return decode(json, GameStartedMessage.class);
            case "OPPONENT_DISCONNECTED": return decode(json, OpponentDisconnectedMessage.class);
            case "OPPONENT_RECONNECTED": return decode(json, OpponentReconnectedMessage.class);
            case "GAME_ENDED": return decode(json, GameEndedMessage.class);
            case "ERROR": return decode(json, ErrorMessage.class);
            default: throw new IllegalArgumentException("Unknown message type: " + type);
        }
    }
}
