package game.realtime;

import game.config.GameConfig;
import game.io.BoardParser;
import game.model.*;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class RealTimeArbiterTest {

    private Board board;
    private RealTimeArbiter arbiter;

    @Before
    public void setUp() {
        board = BoardParser.parse(Arrays.asList(
            "wR . .",
            ". . .",
            ". . bK"
        ));
        arbiter = new RealTimeArbiter(board);
    }

    @Test
    public void noActiveMotionInitially() {
        assertFalse(arbiter.hasActiveMotion());
    }

    @Test
    public void pieceHasNotArrivedBeforeFullDuration() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(0, 2));
        arbiter.advanceTime(1999);
        assertTrue(arbiter.hasActiveMotion());
        assertEquals(new Position(0, 0), rook.getCell());
    }

    @Test
    public void twoCellMoveArrivesAt2000ms() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(0, 2));
        arbiter.advanceTime(2000);
        assertFalse(arbiter.hasActiveMotion());
        assertEquals(new Position(0, 2), rook.getCell());
    }

    @Test
    public void partialWaitsAccumulateToOneFullWait() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(0, 1));
        arbiter.advanceTime(400);
        arbiter.advanceTime(300);
        assertTrue(arbiter.hasActiveMotion());
        arbiter.advanceTime(300);
        assertFalse(arbiter.hasActiveMotion());
    }

    @Test
    public void multipleWaitsAccumulateCorrectly() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(0, 2));
        arbiter.advanceTime(500);
        arbiter.advanceTime(500);
        arbiter.advanceTime(500);
        arbiter.advanceTime(500);
        assertEquals(2000, arbiter.getCurrentTime());
        assertFalse(arbiter.hasActiveMotion());
    }

    @Test
    public void boardStaysUnchangedUntilArrival() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(0, 2));
        assertSame(rook, board.pieceAt(new Position(0, 0)));
        assertNull(board.pieceAt(new Position(0, 2)));
    }

    @Test
    public void arrivalReportsCapturedPiece() {
        Board captureBoard = BoardParser.parse(Arrays.asList("wR bP .", ". . .", ". . ."));
        RealTimeArbiter captureArbiter = new RealTimeArbiter(captureBoard);
        Piece rook = captureBoard.pieceAt(new Position(0, 0));
        captureArbiter.startMotion(rook, new Position(0, 0), new Position(0, 1));
        List<ArrivalEvent> events = captureArbiter.advanceTime(1000);
        assertEquals(1, events.size());
        assertFalse(events.get(0).isKingCaptured());
        assertEquals(PieceState.CAPTURED, events.get(0).getCapturedPiece().getState());
    }

    @Test
    public void arrivalReportsKingCapture() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(2, 2));
        List<ArrivalEvent> events = arbiter.advanceTime(2000);
        assertEquals(1, events.size());
        assertTrue(events.get(0).isKingCaptured());
    }

    @Test
    public void arrivalEntersLongRestThenBecomesIdleAfterItElapses() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(0, 1));
        assertEquals(PieceState.MOVING, rook.getState());
        arbiter.advanceTime(1000);
        assertEquals(PieceState.LONG_REST, rook.getState());
        arbiter.advanceTime(GameConfig.LONG_REST_MS - 1);
        assertEquals(PieceState.LONG_REST, rook.getState());
        arbiter.advanceTime(1);
        assertEquals(PieceState.IDLE, rook.getState());
    }

    @Test
    public void whitePawnPromotesToQueenOnReachingFarRank() {
        Board pawnBoard = BoardParser.parse(Arrays.asList(". . .", "wP . .", ". . ."));
        RealTimeArbiter pawnArbiter = new RealTimeArbiter(pawnBoard);
        Piece pawn = pawnBoard.pieceAt(new Position(1, 0));
        pawnArbiter.startMotion(pawn, new Position(1, 0), new Position(0, 0));
        pawnArbiter.advanceTime(1000);
        assertEquals(PieceKind.QUEEN, pawn.getKind());
    }

    @Test
    public void blackPawnPromotesToQueenOnReachingFarRank() {
        Board pawnBoard = BoardParser.parse(Arrays.asList(". . .", "bP . .", ". . ."));
        RealTimeArbiter pawnArbiter = new RealTimeArbiter(pawnBoard);
        Piece pawn = pawnBoard.pieceAt(new Position(1, 0));
        pawnArbiter.startMotion(pawn, new Position(1, 0), new Position(2, 0));
        pawnArbiter.advanceTime(1000);
        assertEquals(PieceKind.QUEEN, pawn.getKind());
    }

    @Test
    public void pawnNotReachingFarRankDoesNotPromote() {
        Board pawnBoard = BoardParser.parse(Arrays.asList(". . .", ". . .", "wP . .", ". . ."));
        RealTimeArbiter pawnArbiter = new RealTimeArbiter(pawnBoard);
        Piece pawn = pawnBoard.pieceAt(new Position(2, 0));
        pawnArbiter.startMotion(pawn, new Position(2, 0), new Position(1, 0));
        pawnArbiter.advanceTime(1000);
        assertEquals(PieceKind.PAWN, pawn.getKind());
    }

    @Test
    public void markAirborneSetsJumpingStateWithoutCountingAsAnActiveMotion() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.markAirborne(rook);
        assertEquals(PieceState.JUMPING, rook.getState());
        assertFalse(arbiter.hasActiveMotion());
    }

    @Test
    public void movingPieceCannotJump() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(0, 1));
        arbiter.markAirborne(rook);
        // still governed by the real motion, not reset into a fresh jump window
        arbiter.advanceTime(999);
        assertEquals(PieceState.MOVING, rook.getState());
    }

    @Test
    public void capturedPieceCannotJump() {
        Board captureBoard = BoardParser.parse(Arrays.asList("wR bP .", ". . .", ". . ."));
        RealTimeArbiter captureArbiter = new RealTimeArbiter(captureBoard);
        Piece rook = captureBoard.pieceAt(new Position(0, 0));
        Piece pawn = captureBoard.pieceAt(new Position(0, 1));
        captureArbiter.startMotion(rook, new Position(0, 0), new Position(0, 1));
        captureArbiter.advanceTime(1000);
        assertEquals(PieceState.CAPTURED, pawn.getState());

        captureArbiter.markAirborne(pawn);
        assertEquals(PieceState.CAPTURED, pawn.getState());
    }

    @Test
    public void jumpLandsIntoShortRestAfterOneSecondWithNoCollision() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.markAirborne(rook);
        arbiter.advanceTime(999);
        assertEquals(PieceState.JUMPING, rook.getState());
        arbiter.advanceTime(1);
        assertEquals(PieceState.SHORT_REST, rook.getState());
        assertSame(rook, board.pieceAt(new Position(0, 0)));
        arbiter.advanceTime(GameConfig.SHORT_REST_MS);
        assertEquals(PieceState.IDLE, rook.getState());
    }

    @Test
    public void arrivingPieceIsDestroyedByCollisionWithAnAirbornePiece() {
        Board collisionBoard = BoardParser.parse(Arrays.asList("wK bR .", ". . ."));
        RealTimeArbiter collisionArbiter = new RealTimeArbiter(collisionBoard);
        Piece king = collisionBoard.pieceAt(new Position(0, 0));
        Piece rook = collisionBoard.pieceAt(new Position(0, 1));

        collisionArbiter.markAirborne(king);
        collisionArbiter.startMotion(rook, new Position(0, 1), new Position(0, 0));
        List<ArrivalEvent> events = collisionArbiter.advanceTime(1000);

        assertEquals(2, events.size());
        for (ArrivalEvent event : events) assertFalse(event.isKingCaptured());
        assertSame(king, collisionBoard.pieceAt(new Position(0, 0)));
        assertNull(collisionBoard.pieceAt(new Position(0, 1)));
        assertEquals(PieceState.CAPTURED, rook.getState());
        assertEquals(PieceState.SHORT_REST, king.getState());
    }

    @Test
    public void enemyArrivingAfterJumpAlreadyLandedCapturesNormally() {
        Board collisionBoard = BoardParser.parse(Arrays.asList("wK . . bR"));
        RealTimeArbiter collisionArbiter = new RealTimeArbiter(collisionBoard);
        Piece king = collisionBoard.pieceAt(new Position(0, 0));
        Piece rook = collisionBoard.pieceAt(new Position(0, 3));

        collisionArbiter.markAirborne(king);
        collisionArbiter.advanceTime(1000); // jump window fully elapses, king lands (into short_rest)
        assertEquals(PieceState.SHORT_REST, king.getState());

        collisionArbiter.startMotion(rook, new Position(0, 3), new Position(0, 0));
        List<ArrivalEvent> events = collisionArbiter.advanceTime(3000);

        assertEquals(1, events.size());
        assertTrue(events.get(0).isKingCaptured());
        assertSame(rook, collisionBoard.pieceAt(new Position(0, 0)));
        assertEquals(PieceState.CAPTURED, king.getState());
    }

    @Test
    public void restingPieceCannotBeMarkedAirborne() {
        Piece rook = board.pieceAt(new Position(0, 0));
        arbiter.startMotion(rook, new Position(0, 0), new Position(0, 1));
        arbiter.advanceTime(1000); // arrives, enters long_rest
        assertEquals(PieceState.LONG_REST, rook.getState());

        arbiter.markAirborne(rook);
        assertEquals(PieceState.LONG_REST, rook.getState());
    }

    @Test
    public void pieceCapturedWhileRestingDoesNotGetRevivedByItsOwnExpiringRestTimer() {
        Board captureBoard = BoardParser.parse(Arrays.asList(
            "wR . .",
            ". . .",
            ". . bN"));
        RealTimeArbiter captureArbiter = new RealTimeArbiter(captureBoard);
        Piece rook = captureBoard.pieceAt(new Position(0, 0));
        Piece knight = captureBoard.pieceAt(new Position(2, 2));

        captureArbiter.startMotion(rook, new Position(0, 0), new Position(0, 1));
        captureArbiter.advanceTime(1000); // rook arrives, enters long_rest (due to expire at t=4000)
        assertEquals(PieceState.LONG_REST, rook.getState());

        captureArbiter.startMotion(knight, new Position(2, 2), new Position(0, 1));
        captureArbiter.advanceTime(2000); // t=3000: knight arrives, captures the resting rook
        assertEquals(PieceState.CAPTURED, rook.getState());

        captureArbiter.advanceTime(1000); // t=4000: rook's original rest timer would have fired here
        assertEquals(PieceState.CAPTURED, rook.getState());
    }

    @Test
    public void multiplePiecesCanMoveConcurrently() {
        Board multiBoard = BoardParser.parse(Arrays.asList("wR . .", ". . .", "wN . ."));
        RealTimeArbiter multiArbiter = new RealTimeArbiter(multiBoard);
        Piece rook = multiBoard.pieceAt(new Position(0, 0));
        Piece knight = multiBoard.pieceAt(new Position(2, 0));

        multiArbiter.startMotion(rook, new Position(0, 0), new Position(0, 1));
        multiArbiter.startMotion(knight, new Position(2, 0), new Position(2, 1));
        assertEquals(2, multiArbiter.getActiveMotions().size());

        multiArbiter.advanceTime(1000);
        assertEquals(PieceState.LONG_REST, rook.getState());
        assertEquals(PieceState.LONG_REST, knight.getState());
        assertSame(rook, multiBoard.pieceAt(new Position(0, 1)));
        assertSame(knight, multiBoard.pieceAt(new Position(2, 1)));
    }
}
