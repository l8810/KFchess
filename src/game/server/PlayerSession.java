package game.server;

import game.wire.MessageCodec;
import game.wire.ServerMessage;
import org.java_websocket.WebSocket;

/** One live WebSocket connection's server-side state: identity, rating, and current room/role. */
public final class PlayerSession {

    private final WebSocket connection;
    private String username;
    private boolean authenticated;
    private int rating = 1200;
    private String currentRoomId;
    private Role role = Role.NONE;

    public PlayerSession(WebSocket connection) {
        this.connection = connection;
    }

    public WebSocket getConnection() { return connection; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public boolean isAuthenticated() { return authenticated; }
    public void setAuthenticated(boolean authenticated) { this.authenticated = authenticated; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getCurrentRoomId() { return currentRoomId; }
    public void setCurrentRoomId(String currentRoomId) { this.currentRoomId = currentRoomId; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public void send(ServerMessage message) {
        if (connection.isOpen()) connection.send(MessageCodec.encode(message));
    }
}
