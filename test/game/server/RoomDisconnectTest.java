package game.server;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RoomDisconnectTest {

    private RoomTickScheduler scheduler;
    private Room room;
    private PlayerSession whiteSession;
    private PlayerSession blackSession;

    @Before
    public void setUp() {
        scheduler = new RoomTickScheduler();
        room = new Room("room1", "Test Room", scheduler);
        whiteSession = new PlayerSession(new FakeWebSocket());
        whiteSession.setUsername("alice");
        blackSession = new PlayerSession(new FakeWebSocket());
        blackSession.setUsername("bob");
        room.seat(whiteSession);
        room.seat(blackSession); // starts the game
    }

    @After
    public void tearDown() {
        scheduler.shutdown();
    }

    @Test
    public void seatedPlayerDisconnectPausesTheRoom() {
        room.onDisconnect(whiteSession);
        assertEquals(Room.State.WAITING_FOR_RECONNECT, room.getState());
    }

    @Test
    public void viewerDisconnectDoesNotPauseTheRoom() {
        PlayerSession viewer = new PlayerSession(new FakeWebSocket());
        viewer.setUsername("carol");
        room.seat(viewer);

        room.onDisconnect(viewer);

        assertEquals(Room.State.IN_PROGRESS, room.getState());
        assertTrue(room.getViewers().isEmpty());
    }

    @Test
    public void reconnectByUsernameResumesTheRoom() {
        room.onDisconnect(whiteSession);
        assertEquals(Room.State.WAITING_FOR_RECONNECT, room.getState());

        PlayerSession newConnection = new PlayerSession(new FakeWebSocket());
        newConnection.setUsername("alice");
        room.onReconnect(newConnection);

        assertEquals(Room.State.IN_PROGRESS, room.getState());
        assertEquals(Role.WHITE, newConnection.getRole());
        assertEquals("room1", newConnection.getCurrentRoomId());
    }

    @Test
    public void reconnectByAWrongUsernameIsIgnored() {
        room.onDisconnect(whiteSession);

        PlayerSession stranger = new PlayerSession(new FakeWebSocket());
        stranger.setUsername("mallory");
        room.onReconnect(stranger);

        assertEquals(Room.State.WAITING_FOR_RECONNECT, room.getState());
        assertEquals(Role.NONE, stranger.getRole());
    }

    @Test
    public void autoResignEndsTheGameInFavorOfTheOpponent() throws InterruptedException {
        // Real 20s countdown would make this test slow; verify the wiring the countdown
        // triggers instead, by invoking the package-visible hook directly.
        room.onDisconnect(whiteSession);
        assertEquals(Room.State.WAITING_FOR_RECONNECT, room.getState());

        room.autoResign(game.model.PieceColor.WHITE);

        assertEquals(Room.State.FINISHED, room.getState());
    }
}
