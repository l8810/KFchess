package game.server;

import game.server.auth.AuthService;
import game.server.db.Database;
import game.server.db.UserRepository;
import game.wire.ErrorMessage;
import game.wire.GameEndedMessage;
import game.wire.LoginResultMessage;
import game.wire.MessageCodec;
import game.wire.RoomCreatedMessage;
import game.wire.RoomJoinedMessage;
import game.wire.ServerMessage;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Drives the real {@link KfChessServer} end to end over the text protocol, with
 * {@link FakeWebSocket} standing in for the socket layer only - the parser, the
 * dispatcher, auth, rooms, seating, authorization and broadcasting are all the
 * production objects. No port is bound: {@code onOpen}/{@code onMessage}/{@code onClose}
 * are the same callbacks Java-WebSocket would invoke.
 */
public class KfChessServerTest {

    private File dbFile;
    private RoomTickScheduler scheduler;
    private RoomManager rooms;
    private KfChessServer server;

    @Before
    public void setUp() throws IOException {
        dbFile = File.createTempFile("kfchess-server-test-", ".db");
        dbFile.delete();
        Database database = new Database(dbFile.getPath());
        database.init();
        UserRepository users = new UserRepository(database);
        scheduler = new RoomTickScheduler();
        rooms = new RoomManager(scheduler, users);
        server = new KfChessServer(0, rooms, new AuthService(users));
    }

    @After
    public void tearDown() {
        scheduler.shutdown();
        dbFile.delete();
    }

    // ---------- authentication ----------

    @Test
    public void registerOverTheWireReportsSuccessAndTheStartingRating() {
        FakeWebSocket conn = connect();

        server.onMessage(conn, "REGISTER alice secret");

        LoginResultMessage result = lastOfType(conn, LoginResultMessage.class);
        assertTrue(result.isSuccess());
        assertEquals("alice", result.getUsername());
        assertEquals(1200, result.getRating());
    }

    @Test
    public void loginAfterRegisterSucceedsOnAFreshConnection() {
        server.onMessage(connect(), "REGISTER alice secret");

        FakeWebSocket second = connect();
        server.onMessage(second, "LOGIN alice secret");

        assertTrue(lastOfType(second, LoginResultMessage.class).isSuccess());
    }

    @Test
    public void loginWithTheWrongPasswordIsReportedNotThrown() {
        server.onMessage(connect(), "REGISTER alice secret");

        FakeWebSocket conn = connect();
        server.onMessage(conn, "LOGIN alice wrong");

        LoginResultMessage result = lastOfType(conn, LoginResultMessage.class);
        assertFalse(result.isSuccess());
        assertEquals("wrong_password", result.getReason());
    }

    @Test
    public void creatingARoomWithoutLoggingInIsRejected() {
        FakeWebSocket conn = connect();

        server.onMessage(conn, "CREATE_ROOM lobby");

        assertEquals("not_authenticated", lastOfType(conn, ErrorMessage.class).getReason());
    }

    // ---------- rooms and seating ----------

    /**
     * The creator must get ROOM_CREATED and *not* ROOM_JOINED: the client treats
     * ROOM_JOINED as "enter the game now", which would drop the creator into an empty
     * board before they ever saw the id to share.
     */
    @Test
    public void creatingARoomReturnsItsIdWithoutEnteringTheGame() {
        FakeWebSocket conn = login("alice");

        server.onMessage(conn, "CREATE_ROOM lobby");

        RoomCreatedMessage created = lastOfType(conn, RoomCreatedMessage.class);
        assertNotNull(created.getRoomId());
        assertFalse(created.getRoomId().isEmpty());
        assertTrue(typed(conn, RoomJoinedMessage.class).isEmpty());
    }

    @Test
    public void joiningARoomThatDoesNotExistIsRejected() {
        FakeWebSocket conn = login("alice");

        server.onMessage(conn, "JOIN_ROOM nosuchroom");

        assertEquals("room_not_found", lastOfType(conn, ErrorMessage.class).getReason());
    }

    @Test
    public void firstJoinerIsWhiteAndSecondIsBlack() {
        FakeWebSocket white = login("alice");
        server.onMessage(white, "CREATE_ROOM lobby");
        String roomId = lastOfType(white, RoomCreatedMessage.class).getRoomId();

        FakeWebSocket black = login("bob");
        server.onMessage(black, "JOIN_ROOM " + roomId);

        assertEquals("BLACK", lastOfType(black, RoomJoinedMessage.class).getRole());
    }

    @Test
    public void athirdConnectionJoiningTheSameRoomBecomesAViewer() {
        String roomId = startedGame();

        FakeWebSocket viewer = login("carol");
        server.onMessage(viewer, "JOIN_ROOM " + roomId);

        assertEquals("VIEWER", lastOfType(viewer, RoomJoinedMessage.class).getRole());
    }

    @Test
    public void bothSeatedPlayersAreToldTheGameStarted() {
        startedGame();

        assertTrue(hasType(whiteConn, "GAME_STARTED"));
        assertTrue(hasType(blackConn, "GAME_STARTED"));
    }

    // ---------- move authorization and broadcasting ----------

    @Test
    public void movingBeforeJoiningARoomIsRejected() {
        FakeWebSocket conn = login("alice");

        server.onMessage(conn, "WPe2e4");

        assertEquals("not_in_room", lastOfType(conn, ErrorMessage.class).getReason());
    }

    @Test
    public void aPlayerCannotMoveTheOpponentsColor() {
        startedGame();

        server.onMessage(whiteConn, "BPe7e5");

        assertEquals("wrong_color", lastOfType(whiteConn, ErrorMessage.class).getReason());
    }

    @Test
    public void aViewerCannotMove() {
        String roomId = startedGame();
        FakeWebSocket viewer = login("carol");
        server.onMessage(viewer, "JOIN_ROOM " + roomId);

        server.onMessage(viewer, "WPe2e4");

        assertEquals("viewer_cannot_move", lastOfType(viewer, ErrorMessage.class).getReason());
    }

    @Test
    public void anIllegalMoveIsRejectedByTheEngineAndReportedBack() {
        startedGame();

        // A rook boxed in by its own pieces on the starting rank.
        server.onMessage(whiteConn, "WRa1a5");

        assertFalse(typed(whiteConn, ErrorMessage.class).isEmpty());
    }

    /**
     * The checklist item that matters most for a two-player game: both seats are fed
     * the same broadcast. Compares the common prefix of what each side received, since
     * the room's 30ms tick keeps appending while the assertion runs.
     */
    @Test
    public void bothClientsReceiveIdenticalSnapshots() throws InterruptedException {
        startedGame();

        server.onMessage(whiteConn, "WPe2e4");
        awaitSnapshots();

        List<String> whiteSnapshots = snapshotsOf(whiteConn);
        List<String> blackSnapshots = snapshotsOf(blackConn);
        int common = Math.min(whiteSnapshots.size(), blackSnapshots.size());

        assertTrue("expected at least one broadcast snapshot", common > 0);
        for (int i = 0; i < common; i++) {
            assertEquals("snapshot #" + i + " differed between the two clients",
                whiteSnapshots.get(i), blackSnapshots.get(i));
        }
    }

    // ---------- resignation and disconnect ----------

    @Test
    public void resigningEndsTheGameForBothPlayers() {
        startedGame();

        server.onMessage(whiteConn, "RESIGN");

        GameEndedMessage whiteView = lastOfType(whiteConn, GameEndedMessage.class);
        GameEndedMessage blackView = lastOfType(blackConn, GameEndedMessage.class);
        assertEquals("resignation", whiteView.getReason());
        assertEquals("BLACK", whiteView.getWinnerColor());
        assertEquals("BLACK", blackView.getWinnerColor());
    }

    /** Winner and loser each see their own new rating first, so the two views must differ. */
    @Test
    public void resignationUpdatesBothRatingsAndTellsEachPlayerTheirOwn() {
        startedGame();

        server.onMessage(whiteConn, "RESIGN");

        GameEndedMessage whiteView = lastOfType(whiteConn, GameEndedMessage.class);
        GameEndedMessage blackView = lastOfType(blackConn, GameEndedMessage.class);
        assertNotNull(whiteView.getYourNewRating());
        assertNotNull(blackView.getYourNewRating());
        assertTrue("the loser's rating should drop", whiteView.getYourNewRating() < 1200);
        assertTrue("the winner's rating should rise", blackView.getYourNewRating() > 1200);
        assertEquals(whiteView.getYourNewRating(), blackView.getOpponentNewRating());
    }

    @Test
    public void aSeatedPlayerDroppingPausesTheRoom() {
        String roomId = startedGame();

        server.onClose(whiteConn, 1006, "lost", true);

        assertEquals(Room.State.WAITING_FOR_RECONNECT, roomOf(roomId).getState());
    }

    @Test
    public void loggingBackInAfterADropResumesTheSameRoom() {
        String roomId = startedGame();
        server.onClose(whiteConn, 1006, "lost", true);

        FakeWebSocket rejoin = connect();
        server.onMessage(rejoin, "LOGIN alice secret");

        assertEquals(Room.State.IN_PROGRESS, roomOf(roomId).getState());
        assertEquals("WHITE", lastOfType(rejoin, RoomJoinedMessage.class).getRole());
    }

    @Test
    public void closingAConnectionThatNeverLoggedInIsHarmless() {
        FakeWebSocket conn = connect();

        server.onClose(conn, 1000, "bye", true);

        assertTrue(conn.sentSoFar().isEmpty());
    }

    // ---------- malformed input ----------

    @Test
    public void anUnknownKeywordGetsAnErrorRatherThanClosingTheConnection() {
        FakeWebSocket conn = login("alice");

        server.onMessage(conn, "FOOBAR 1 2 3");

        assertEquals("unknown_keyword:FOOBAR", lastOfType(conn, ErrorMessage.class).getReason());
        assertTrue(conn.isOpen());
    }

    @Test
    public void anEmptyLineGetsAnError() {
        FakeWebSocket conn = login("alice");

        server.onMessage(conn, "   ");

        assertEquals("empty_command", lastOfType(conn, ErrorMessage.class).getReason());
    }

    @Test
    public void aMessageFromAnUnregisteredSocketIsIgnored() {
        server.onMessage(new FakeWebSocket(), "REGISTER alice secret");
        // Reaching here without an exception is the assertion: find() returned null and
        // onMessage returned early rather than dereferencing a missing session.
    }

    // ---------- helpers ----------

    private FakeWebSocket whiteConn;
    private FakeWebSocket blackConn;

    private FakeWebSocket connect() {
        FakeWebSocket conn = new FakeWebSocket();
        server.onOpen(conn, null);
        return conn;
    }

    private FakeWebSocket login(String username) {
        FakeWebSocket conn = connect();
        server.onMessage(conn, "REGISTER " + username + " secret");
        return conn;
    }

    /** Seats two players in a fresh room, starting the game. Returns the room id. */
    private String startedGame() {
        whiteConn = login("alice");
        server.onMessage(whiteConn, "CREATE_ROOM lobby");
        String roomId = lastOfType(whiteConn, RoomCreatedMessage.class).getRoomId();

        blackConn = login("bob");
        server.onMessage(blackConn, "JOIN_ROOM " + roomId);
        return roomId;
    }

    private Room roomOf(String roomId) {
        Room room = rooms.find(roomId);
        assertNotNull("room " + roomId + " should still be registered", room);
        return room;
    }

    private void awaitSnapshots() throws InterruptedException {
        long deadline = System.currentTimeMillis() + 2000;
        while (System.currentTimeMillis() < deadline) {
            if (!snapshotsOf(whiteConn).isEmpty() && !snapshotsOf(blackConn).isEmpty()) return;
            Thread.sleep(10);
        }
    }

    private static List<String> snapshotsOf(FakeWebSocket conn) {
        List<String> result = new ArrayList<>();
        for (String json : conn.sentSoFar()) {
            if ("SNAPSHOT".equals(MessageCodec.readType(json))) result.add(json);
        }
        return result;
    }

    private static boolean hasType(FakeWebSocket conn, String type) {
        for (String json : conn.sentSoFar()) {
            if (type.equals(MessageCodec.readType(json))) return true;
        }
        return false;
    }

    private static <T extends ServerMessage> List<T> typed(FakeWebSocket conn, Class<T> clazz) {
        List<T> result = new ArrayList<>();
        for (String json : conn.sentSoFar()) {
            ServerMessage message = MessageCodec.decodeAny(json);
            if (clazz.isInstance(message)) result.add(clazz.cast(message));
        }
        return result;
    }

    private static <T extends ServerMessage> T lastOfType(FakeWebSocket conn, Class<T> clazz) {
        List<T> all = typed(conn, clazz);
        if (all.isEmpty()) {
            throw new AssertionError("no " + clazz.getSimpleName() + " was sent to this connection");
        }
        return all.get(all.size() - 1);
    }
}
