package game.server;

import org.java_websocket.WebSocket;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks live sessions by socket, plus (for the Layer 6 disconnect/reconnect flow)
 * which usernames currently have a room waiting for them to reconnect.
 */
public final class SessionManager {

    private final Map<WebSocket, PlayerSession> bySocket = new ConcurrentHashMap<>();
    private final Map<String, Room> pendingReconnect = new ConcurrentHashMap<>();

    public PlayerSession register(WebSocket socket) {
        PlayerSession session = new PlayerSession(socket);
        bySocket.put(socket, session);
        return session;
    }

    public PlayerSession find(WebSocket socket) {
        return bySocket.get(socket);
    }

    public void unregister(WebSocket socket) {
        bySocket.remove(socket);
    }

    public void markPendingReconnect(String username, Room room) {
        pendingReconnect.put(username, room);
    }

    /** Removes and returns the room a username was disconnected from, or null if none is pending. */
    public Room takePendingReconnect(String username) {
        return pendingReconnect.remove(username);
    }
}
