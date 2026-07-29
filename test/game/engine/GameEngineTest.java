package game.engine;

import game.io.BoardParser;
import game.io.BoardPrinter;
import game.model.Board;
import game.model.Position;
import game.realtime.RealTimeArbiter;
import game.rules.PieceRuleRegistry;
import game.rules.RuleEngine;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class GameEngineTest {

    private GameEngine engine;
    private Board board;

    private GameEngine buildEngine(Board b) {
        return new GameEngine(b, new RuleEngine(PieceRuleRegistry.standard()), new RealTimeArbiter(b));
    }

    @Before
    public void setUp() {
        board = BoardParser.parse(Arrays.asList(
            "bR bN bB bQ bK bB bN bR",
            "bP bP bP bP bP bP bP bP",
            ". . . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            "wP wP wP wP wP wP wP wP",
            "wR wN wB wQ wK wB wN wR"
        ));
        engine = buildEngine(board);
    }

    @Test
    public void gameNotOverInitially() {
        assertFalse(engine.isGameOver());
    }

    @Test
    public void checksGameOverBeforeValidation() {
        Board b = BoardParser.parse(Arrays.asList("wR . bK", ". . .", ". . ."));
        GameEngine e = buildEngine(b);
        e.requestMove(new Position(0, 0), new Position(0, 2));
        e.wait(2000);
        assertTrue(e.isGameOver());
        MoveResult r = e.requestMove(new Position(0, 2), new Position(0, 0));
        assertFalse(r.isAccepted());
        assertEquals(MoveResult.GAME_OVER, r.getReason());
    }

    @Test
    public void delegatesLegalMoveToRuleEngine() {
        MoveResult r = engine.requestMove(new Position(6, 0), new Position(5, 0));
        assertTrue(r.isAccepted());
        assertEquals(MoveResult.OK, r.getReason());
    }

    @Test
    public void delegatesIllegalMoveToRuleEngine() {
        MoveResult r = engine.requestMove(new Position(7, 0), new Position(5, 2));
        assertFalse(r.isAccepted());
        assertEquals("illegal_piece_move", r.getReason());
    }

    @Test
    public void invalidCommandDoesNotMutateBoardOrStartMotion() {
        engine.requestMove(new Position(7, 0), new Position(5, 2));
        assertFalse(engine.snapshot().getPieces().isEmpty());
        assertEquals(
            "bR bN bB bQ bK bB bN bR\n" +
            "bP bP bP bP bP bP bP bP\n" +
            ". . . . . . . .\n" +
            ". . . . . . . .\n" +
            ". . . . . . . .\n" +
            ". . . . . . . .\n" +
            "wP wP wP wP wP wP wP wP\n" +
            "wR wN wB wQ wK wB wN wR",
            BoardPrinter.print(board));
    }

    @Test
    public void rejectsMovingTheSameBusyPieceAgain() {
        // The piece stays logically on its source cell until it arrives, so a second
        // move request naming that same source cell targets the still-busy piece.
        engine.requestMove(new Position(6, 0), new Position(4, 0));
        MoveResult r = engine.requestMove(new Position(6, 0), new Position(5, 0));
        assertFalse(r.isAccepted());
        assertEquals(MoveResult.MOTION_IN_PROGRESS, r.getReason());
    }

    @Test
    public void allowsMovingADifferentPieceWhileAnotherIsBusy() {
        engine.requestMove(new Position(6, 0), new Position(5, 0));
        MoveResult r = engine.requestMove(new Position(6, 1), new Position(5, 1));
        assertTrue(r.isAccepted());
    }

    @Test
    public void requestJumpAcceptsAnIdlePiece() {
        MoveResult r = engine.requestJump(new Position(6, 0));
        assertTrue(r.isAccepted());
    }

    @Test
    public void requestJumpRejectsAnEmptyCell() {
        MoveResult r = engine.requestJump(new Position(4, 0));
        assertFalse(r.isAccepted());
    }

    @Test
    public void requestJumpRejectsABusyPiece() {
        engine.requestJump(new Position(6, 0));
        MoveResult r = engine.requestJump(new Position(6, 0));
        assertFalse(r.isAccepted());
        assertEquals(MoveResult.MOTION_IN_PROGRESS, r.getReason());
    }

    @Test
    public void pieceCannotMoveAgainDuringRestAfterArriving() {
        engine.requestMove(new Position(6, 0), new Position(5, 0));
        engine.wait(1000); // arrival: now in long_rest
        MoveResult r = engine.requestMove(new Position(5, 0), new Position(4, 0));
        assertFalse(r.isAccepted());
        assertEquals(MoveResult.MOTION_IN_PROGRESS, r.getReason());
    }

    @Test
    public void pieceCanMoveAgainOnceRestElapses() {
        engine.requestMove(new Position(6, 0), new Position(5, 0));
        engine.wait(1000 + game.config.GameConfig.LONG_REST_MS);
        MoveResult r = engine.requestMove(new Position(5, 0), new Position(4, 0));
        assertTrue(r.isAccepted());
    }

    @Test
    public void waitDelegatesToRealTimeArbiter() {
        engine.requestMove(new Position(6, 0), new Position(5, 0));
        engine.wait(999);
        assertEquals(".", tokenAt(board, 5, 0));
        engine.wait(1);
        assertEquals("wP", tokenAt(board, 5, 0));
    }

    private String tokenAt(Board b, int row, int col) {
        String[] lines = BoardPrinter.print(b).split("\n");
        return lines[row].trim().split("\\s+")[col];
    }
}
