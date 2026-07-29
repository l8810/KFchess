package game.server;

import game.model.PieceColor;
import game.model.PieceKind;
import game.model.Position;
import game.wire.MoveCommand;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

public class RoomAuthorizationTest {

    private RoomTickScheduler scheduler;
    private Room room;
    private PlayerSession whiteSession;
    private PlayerSession blackSession;
    private PlayerSession viewerSession;

    @Before
    public void setUp() {
        scheduler = new RoomTickScheduler();
        room = new Room("room1", "Test Room", scheduler);
        whiteSession = new PlayerSession(new FakeWebSocket());
        blackSession = new PlayerSession(new FakeWebSocket());
        viewerSession = new PlayerSession(new FakeWebSocket());

        assertEquals(Role.WHITE, room.seat(whiteSession));
        assertEquals(Role.BLACK, room.seat(blackSession)); // starts the game/ticking
        assertEquals(Role.VIEWER, room.seat(viewerSession));
    }

    @After
    public void tearDown() {
        scheduler.shutdown();
    }

    @Test
    public void viewerCannotMove() {
        MoveCommand move = new MoveCommand(PieceColor.WHITE, PieceKind.QUEEN, new Position(6, 4), new Position(3, 4));
        AuthorizationResult result = room.authorize(viewerSession, move);
        assertFalse(result.isAllowed());
        assertEquals("viewer_cannot_move", result.getReason());
    }

    @Test
    public void viewerCannotResign() {
        AuthorizationResult result = room.authorize(viewerSession, new game.wire.ResignCommand());
        assertFalse(result.isAllowed());
        assertEquals("viewer_cannot_move", result.getReason());
    }

    @Test
    public void wrongColorMoveIsRejected() {
        MoveCommand move = new MoveCommand(PieceColor.BLACK, PieceKind.QUEEN, new Position(6, 4), new Position(3, 4));
        AuthorizationResult result = room.authorize(whiteSession, move);
        assertFalse(result.isAllowed());
        assertEquals("wrong_color", result.getReason());
    }

    @Test
    public void legitimateMoveIsAccepted() {
        MoveCommand move = new MoveCommand(PieceColor.WHITE, PieceKind.QUEEN, new Position(6, 4), new Position(3, 4));
        AuthorizationResult result = room.authorize(whiteSession, move);
        assertTrue(result.isAllowed());
    }

    @Test
    public void sessionNotInRoomIsRejected() {
        PlayerSession stranger = new PlayerSession(new FakeWebSocket());
        MoveCommand move = new MoveCommand(PieceColor.WHITE, PieceKind.QUEEN, new Position(6, 4), new Position(3, 4));
        AuthorizationResult result = room.authorize(stranger, move);
        assertFalse(result.isAllowed());
        assertEquals("not_in_room", result.getReason());
    }
}
