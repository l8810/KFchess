package game.server;

import game.engine.MoveResult;
import game.server.auth.AuthResult;
import game.server.auth.AuthService;
import game.server.logging.ServerLog;
import game.wire.CancelPlayCommand;
import game.wire.ClientCommand;
import game.wire.CommandParser;
import game.wire.CreateRoomCommand;
import game.wire.ErrorMessage;
import game.wire.JoinRoomCommand;
import game.wire.JumpCommand;
import game.wire.LoginCommand;
import game.wire.LoginResultMessage;
import game.wire.MatchFoundMessage;
import game.wire.MoveCommand;
import game.wire.NoMatchMessage;
import game.wire.PlayCommand;
import game.wire.RegisterCommand;
import game.wire.ResignCommand;
import game.wire.RoomCreatedMessage;
import game.wire.RoomJoinedMessage;
import game.wire.UnknownCommand;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;

import java.net.InetSocketAddress;
import java.util.logging.Level;

/**
 * The one WebSocket endpoint for the whole process. Parses each incoming line with
 * {@link CommandParser}, then routes it to the right collaborator - never touches
 * {@code GameEngine} directly, that's {@link Room}'s job (after {@link Room#authorize}
 * has cleared the command).
 */
public class KfChessServer extends WebSocketServer {

    private final SessionManager sessions = new SessionManager();
    private final RoomManager rooms;
    private final AuthService auth;
    private final MatchmakingQueue matchmaking = new MatchmakingQueue();

    public KfChessServer(int port, RoomManager rooms, AuthService auth) {
        super(new InetSocketAddress(port));
        this.rooms = rooms;
        this.auth = auth;
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        sessions.register(conn);
        ServerLog.LOGGER.info("connect: " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        PlayerSession session = sessions.find(conn);
        if (session != null) {
            ServerLog.LOGGER.info("disconnect: " + describe(session) + " code=" + code + " reason=" + reason);
            Room room = currentRoom(session);
            if (room != null) {
                room.onDisconnect(session);
                if (room.getState() == Room.State.WAITING_FOR_RECONNECT && session.getUsername() != null) {
                    sessions.markPendingReconnect(session.getUsername(), room);
                }
            }
            matchmaking.cancel(session);
        }
        sessions.unregister(conn);
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        PlayerSession session = sessions.find(conn);
        if (session == null) return;
        ClientCommand command = CommandParser.parse(message, boardHeightFor(session));
        if (!(command instanceof game.wire.LoginCommand) && !(command instanceof game.wire.RegisterCommand)) {
            ServerLog.LOGGER.fine("command from " + describe(session) + ": " + message);
        } else {
            ServerLog.LOGGER.fine("command from " + describe(session) + ": " + command.getClass().getSimpleName() + " (credentials redacted)");
        }
        dispatch(session, command);
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        ServerLog.LOGGER.log(Level.WARNING, "connection error", ex);
    }

    @Override
    public void onStart() {
        ServerLog.LOGGER.info("server started on port " + getPort());
    }

    private String describe(PlayerSession session) {
        return session.getUsername() != null ? session.getUsername() : "(anonymous)";
    }

    private int boardHeightFor(PlayerSession session) {
        Room room = currentRoom(session);
        return room == null ? 8 : room.getBoardHeight();
    }

    private Room currentRoom(PlayerSession session) {
        String roomId = session.getCurrentRoomId();
        return roomId == null ? null : rooms.find(roomId);
    }

    private void dispatch(PlayerSession session, ClientCommand command) {
        if (command instanceof LoginCommand loginCommand) { handleLogin(session, loginCommand); return; }
        if (command instanceof RegisterCommand registerCommand) { handleRegister(session, registerCommand); return; }
        if (command instanceof CreateRoomCommand createRoomCommand) { handleCreateRoom(session, createRoomCommand); return; }
        if (command instanceof JoinRoomCommand joinRoomCommand) { handleJoinRoom(session, joinRoomCommand); return; }
        if (command instanceof MoveCommand moveCommand) { handleMove(session, moveCommand); return; }
        if (command instanceof JumpCommand jumpCommand) { handleJump(session, jumpCommand); return; }
        if (command instanceof ResignCommand) { handleResign(session); return; }
        if (command instanceof PlayCommand) { handlePlay(session); return; }
        if (command instanceof CancelPlayCommand) { matchmaking.cancel(session); return; }
        if (command instanceof UnknownCommand unknownCommand) { session.send(new ErrorMessage(unknownCommand.getReason())); return; }
        session.send(new ErrorMessage("not_supported_yet"));
    }

    private void handlePlay(PlayerSession session) {
        if (!session.isAuthenticated()) { session.send(new ErrorMessage("not_authenticated")); return; }
        matchmaking.enqueue(session);
    }

    /** Scheduled periodically (~1s) by ServerMain via the shared RoomTickScheduler. */
    public void runMatchmakingScan() {
        MatchmakingQueue.TickResult result = matchmaking.tick();
        for (MatchmakingQueue.MatchedPair pair : result.getMatches()) {
            PlayerSession white = pair.getWhite();
            PlayerSession black = pair.getBlack();
            Room room = rooms.createRoom(white.getUsername() + " vs " + black.getUsername());
            room.seat(white);
            room.seat(black);
            white.send(new MatchFoundMessage(room.getId(), "WHITE", black.getUsername(), black.getRating()));
            black.send(new MatchFoundMessage(room.getId(), "BLACK", white.getUsername(), white.getRating()));
            ServerLog.LOGGER.info("matchmaking: matched " + white.getUsername() + " (white) vs "
                + black.getUsername() + " (black) in room " + room.getId());
        }
        for (PlayerSession session : result.getTimedOut()) {
            session.send(new NoMatchMessage("timeout"));
            ServerLog.LOGGER.info("matchmaking: timeout for " + describe(session));
        }
    }

    private void handleLogin(PlayerSession session, LoginCommand command) {
        AuthResult result = auth.login(command.getUsername(), command.getPassword());
        applyAuthResult(session, result);
    }

    private void handleRegister(PlayerSession session, RegisterCommand command) {
        AuthResult result = auth.register(command.getUsername(), command.getPassword());
        applyAuthResult(session, result);
    }

    private void applyAuthResult(PlayerSession session, AuthResult result) {
        if (!result.isSuccess()) {
            session.send(new LoginResultMessage(false, result.getReason(), null, 0));
            ServerLog.LOGGER.info("auth failed: reason=" + result.getReason());
            return;
        }
        session.setUsername(result.getUsername());
        session.setAuthenticated(true);
        session.setRating(result.getRating());
        session.send(new LoginResultMessage(true, null, result.getUsername(), result.getRating()));
        ServerLog.LOGGER.info("auth succeeded: " + result.getUsername() + " rating=" + result.getRating());

        Room pendingRoom = sessions.takePendingReconnect(result.getUsername());
        if (pendingRoom != null) {
            ServerLog.LOGGER.info("reconnect: " + result.getUsername() + " resuming room " + pendingRoom.getId());
            pendingRoom.onReconnect(session);
        }
    }

    /**
     * The creator only gets {@link RoomCreatedMessage} (carrying the id they need to hand to
     * their opponent) - not {@link RoomJoinedMessage}, which {@link game.client.ui.HomeWindow}
     * treats as "enter the game now". Sending both would yank the creator straight into an
     * empty, one-player game window before they ever saw the room id to share.
     */
    private void handleCreateRoom(PlayerSession session, CreateRoomCommand command) {
        if (!session.isAuthenticated()) { session.send(new ErrorMessage("not_authenticated")); return; }
        Room room = rooms.createRoom(command.getName());
        room.seat(session);
        session.send(new RoomCreatedMessage(room.getId()));
        ServerLog.LOGGER.info("room created: " + room.getId() + " by " + describe(session));
    }

    private void handleJoinRoom(PlayerSession session, JoinRoomCommand command) {
        if (!session.isAuthenticated()) { session.send(new ErrorMessage("not_authenticated")); return; }
        Room room = rooms.find(command.getRoomId());
        if (room == null) { session.send(new ErrorMessage("room_not_found")); return; }
        Role role = room.seat(session);
        session.send(new RoomJoinedMessage(room.getId(), role.name()));
        ServerLog.LOGGER.info("room joined: " + room.getId() + " by " + describe(session) + " as " + role);
    }

    private void handleMove(PlayerSession session, MoveCommand command) {
        Room room = currentRoom(session);
        if (room == null) { session.send(new ErrorMessage("not_in_room")); return; }
        AuthorizationResult authorization = room.authorize(session, command);
        if (!authorization.isAllowed()) { session.send(new ErrorMessage(authorization.getReason())); return; }
        MoveResult result = room.applyMove(command);
        if (!result.isAccepted()) session.send(new ErrorMessage(result.getReason()));
    }

    private void handleJump(PlayerSession session, JumpCommand command) {
        Room room = currentRoom(session);
        if (room == null) { session.send(new ErrorMessage("not_in_room")); return; }
        AuthorizationResult authorization = room.authorize(session, command);
        if (!authorization.isAllowed()) { session.send(new ErrorMessage(authorization.getReason())); return; }
        MoveResult result = room.applyJump(command);
        if (!result.isAccepted()) session.send(new ErrorMessage(result.getReason()));
    }

    private void handleResign(PlayerSession session) {
        Room room = currentRoom(session);
        if (room == null) { session.send(new ErrorMessage("not_in_room")); return; }
        AuthorizationResult authorization = room.authorize(session, new ResignCommand());
        if (!authorization.isAllowed()) { session.send(new ErrorMessage(authorization.getReason())); return; }
        room.resign(session);
    }
}
