package game.wire;

import game.engine.GameSnapshot;
import game.engine.MoveLogEntry;
import game.model.PieceColor;
import game.model.PieceKind;
import game.model.PieceState;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Round-trips every {@link ServerMessage} subtype through the codec. Server and client
 * are separate processes, so a field that survives {@code encode} but not {@code decode}
 * would only ever show up as a silently missing value on the far side.
 */
public class MessageCodecTest {

    @Test
    public void encodeCarriesTheTypeDiscriminator() {
        String json = MessageCodec.encode(new ErrorMessage("not_in_room"));

        assertEquals("ERROR", MessageCodec.readType(json));
        assertTrue(json.contains("not_in_room"));
    }

    @Test
    public void decodeAnyPicksTheConcreteSubtypeForEveryMessage() {
        assertType(SnapshotMessage.class, new SnapshotMessage(emptySnapshot()));
        assertType(LoginResultMessage.class, new LoginResultMessage(true, null, "alice", 1200));
        assertType(MatchFoundMessage.class, new MatchFoundMessage("room1", "WHITE", "bob", 1190));
        assertType(NoMatchMessage.class, new NoMatchMessage("timeout"));
        assertType(RoomCreatedMessage.class, new RoomCreatedMessage("abc123"));
        assertType(RoomJoinedMessage.class, new RoomJoinedMessage("abc123", "BLACK"));
        assertType(GameStartedMessage.class, new GameStartedMessage());
        assertType(OpponentDisconnectedMessage.class, new OpponentDisconnectedMessage(20));
        assertType(OpponentReconnectedMessage.class, new OpponentReconnectedMessage());
        assertType(GameEndedMessage.class, new GameEndedMessage("WHITE", "resignation", 1216, 1184));
        assertType(ErrorMessage.class, new ErrorMessage("wrong_color"));
    }

    @Test
    public void loginResultRoundTripsAllFields() {
        LoginResultMessage decoded = roundTrip(new LoginResultMessage(true, null, "alice", 1284));

        assertTrue(decoded.isSuccess());
        assertNull(decoded.getReason());
        assertEquals("alice", decoded.getUsername());
        assertEquals(1284, decoded.getRating());
    }

    @Test
    public void failedLoginResultRoundTripsItsReason() {
        LoginResultMessage decoded = roundTrip(new LoginResultMessage(false, "wrong_password", null, 0));

        assertFalse(decoded.isSuccess());
        assertEquals("wrong_password", decoded.getReason());
        assertNull(decoded.getUsername());
    }

    @Test
    public void gameEndedRoundTripsBothRatings() {
        GameEndedMessage decoded = roundTrip(new GameEndedMessage("BLACK", "king_captured", 1184, 1216));

        assertEquals("BLACK", decoded.getWinnerColor());
        assertEquals("king_captured", decoded.getReason());
        assertEquals(Integer.valueOf(1184), decoded.getYourNewRating());
        assertEquals(Integer.valueOf(1216), decoded.getOpponentNewRating());
    }

    /** A viewer's GAME_ENDED carries no ratings at all - the nulls have to survive the trip. */
    @Test
    public void gameEndedWithoutRatingsDecodesBackToNulls() {
        GameEndedMessage decoded = roundTrip(new GameEndedMessage(null, "resignation", null, null));

        assertNull(decoded.getWinnerColor());
        assertEquals("resignation", decoded.getReason());
        assertNull(decoded.getYourNewRating());
        assertNull(decoded.getOpponentNewRating());
    }

    @Test
    public void matchFoundRoundTripsTheOpponentDetails() {
        MatchFoundMessage decoded = roundTrip(new MatchFoundMessage("room7", "WHITE", "bob", 1190));

        assertEquals("room7", decoded.getRoomId());
        assertEquals("WHITE", decoded.getColor());
        assertEquals("bob", decoded.getOpponentUsername());
        assertEquals(1190, decoded.getOpponentRating());
    }

    @Test
    public void roomMessagesRoundTrip() {
        assertEquals("abc123", roundTrip(new RoomCreatedMessage("abc123")).getRoomId());

        RoomJoinedMessage joined = roundTrip(new RoomJoinedMessage("abc123", "VIEWER"));
        assertEquals("abc123", joined.getRoomId());
        assertEquals("VIEWER", joined.getRole());
    }

    @Test
    public void disconnectCountdownRoundTrips() {
        assertEquals(14, roundTrip(new OpponentDisconnectedMessage(14)).getSecondsLeft());
    }

    /** The heaviest payload: it is broadcast on every 30ms tick, so it has to survive intact. */
    @Test
    public void snapshotRoundTripsPiecesScoresAndMoveLog() {
        List<GameSnapshot.PieceView> pieces = Arrays.asList(
            new GameSnapshot.PieceView("w-king-1", PieceKind.KING, PieceColor.WHITE, 400, 700, PieceState.IDLE, 0),
            new GameSnapshot.PieceView("b-pawn-3", PieceKind.PAWN, PieceColor.BLACK, 250, 150, PieceState.MOVING, 640));
        List<MoveLogEntry> moves = Arrays.asList(
            new MoveLogEntry(PieceColor.WHITE, "e4", 0),
            new MoveLogEntry(PieceColor.BLACK, "Nxe4", 11700));
        GameSnapshot original = new GameSnapshot(8, 8, pieces, 6, 3, true, PieceColor.WHITE, 2, 1, moves);

        GameSnapshot decoded = roundTrip(new SnapshotMessage(original)).getSnapshot();

        assertEquals(8, decoded.getBoardWidth());
        assertEquals(8, decoded.getBoardHeight());
        assertEquals(Integer.valueOf(6), decoded.getSelectedRow());
        assertEquals(Integer.valueOf(3), decoded.getSelectedCol());
        assertTrue(decoded.isGameOver());
        assertEquals(PieceColor.WHITE, decoded.getWinner());
        assertEquals(2, decoded.getWhiteScore());
        assertEquals(1, decoded.getBlackScore());

        assertEquals(2, decoded.getPieces().size());
        GameSnapshot.PieceView pawn = decoded.getPieces().get(1);
        assertEquals("b-pawn-3", pawn.getId());
        assertEquals(PieceKind.PAWN, pawn.getKind());
        assertEquals(PieceColor.BLACK, pawn.getColor());
        assertEquals(250, pawn.getPixelX());
        assertEquals(150, pawn.getPixelY());
        assertEquals(PieceState.MOVING, pawn.getState());
        assertEquals(640, pawn.getStateElapsedMillis());

        assertEquals(2, decoded.getMoves().size());
        assertEquals("Nxe4", decoded.getMoves().get(1).getNotation());
        assertEquals(PieceColor.BLACK, decoded.getMoves().get(1).getColor());
        assertEquals(11700, decoded.getMoves().get(1).getElapsedMillis());
    }

    @Test
    public void snapshotOfAnUndecidedGameKeepsWinnerNull() {
        GameSnapshot decoded = roundTrip(new SnapshotMessage(emptySnapshot())).getSnapshot();

        assertFalse(decoded.isGameOver());
        assertNull(decoded.getWinner());
        assertNull(decoded.getSelectedRow());
        assertTrue(decoded.getPieces().isEmpty());
    }

    @Test(expected = IllegalArgumentException.class)
    public void decodeAnyRejectsAnUnknownType() {
        MessageCodec.decodeAny("{\"type\":\"NOT_A_REAL_TYPE\"}");
    }

    private static <T extends ServerMessage> T roundTrip(T message) {
        @SuppressWarnings("unchecked")
        T decoded = (T) MessageCodec.decodeAny(MessageCodec.encode(message));
        return decoded;
    }

    private static void assertType(Class<? extends ServerMessage> expected, ServerMessage message) {
        ServerMessage decoded = MessageCodec.decodeAny(MessageCodec.encode(message));
        assertEquals(expected, decoded.getClass());
        assertEquals(message.getType(), decoded.getType());
    }

    private static GameSnapshot emptySnapshot() {
        return new GameSnapshot(8, 8, Collections.emptyList(), null, null, false, null, 0, 0,
            Collections.emptyList());
    }
}
