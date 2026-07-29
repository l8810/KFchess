package game.input;

import game.engine.GameEngine;
import game.engine.MoveResult;
import game.io.BoardParser;
import game.model.Board;
import game.model.Position;
import game.realtime.RealTimeArbiter;
import game.rules.PieceRuleRegistry;
import game.rules.RuleEngine;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class ControllerTest {

    /** Records the last requestMove arguments without touching the real engine logic. */
    private static final class RecordingGameEngine extends GameEngine {
        Position lastSource;
        Position lastDestination;

        RecordingGameEngine(Board board) {
            super(board, new RuleEngine(PieceRuleRegistry.standard()), new RealTimeArbiter(board));
        }

        @Override
        public MoveResult requestMove(Position source, Position destination) {
            lastSource = source;
            lastDestination = destination;
            return super.requestMove(source, destination);
        }
    }

    private Board board;
    private Controller controller;
    private RecordingGameEngine engine;

    @Before
    public void setUp() {
        board = BoardParser.parse(Arrays.asList(
            "wR . .",
            ". . .",
            ". . bK"
        ));
        engine = new RecordingGameEngine(board);
        controller = new Controller(new BoardMapper(100, board.getWidth(), board.getHeight()), engine, board);
    }

    @Test
    public void firstClickOnPieceSelectsIt() {
        ControllerResult result = controller.click(50, 50);
        assertEquals(ControllerResult.Type.SELECTED, result.getType());
        assertEquals(new Position(0, 0), controller.getSelectedCell());
    }

    @Test
    public void firstClickOnEmptyCellLeavesSelectionEmpty() {
        ControllerResult result = controller.click(150, 150);
        assertEquals(ControllerResult.Type.IGNORED, result.getType());
        assertNull(controller.getSelectedCell());
    }

    @Test
    public void outsideClickWithNoSelectionIsIgnored() {
        ControllerResult result = controller.click(9999, 9999);
        assertEquals(ControllerResult.Type.IGNORED, result.getType());
    }

    @Test
    public void outsideClickWithSelectionClearsItAndSendsNoCommand() {
        controller.click(50, 50);
        ControllerResult result = controller.click(9999, 9999);
        assertEquals(ControllerResult.Type.SELECTION_CLEARED, result.getType());
        assertNull(controller.getSelectedCell());
        assertNull(engine.lastSource);
    }

    @Test
    public void secondInBoardClickSendsCorrectSourceAndDestination() {
        controller.click(50, 50);
        controller.click(150, 50);
        assertEquals(new Position(0, 0), engine.lastSource);
        assertEquals(new Position(0, 1), engine.lastDestination);
    }

    @Test
    public void secondInBoardClickClearsSelection() {
        controller.click(50, 50);
        controller.click(150, 50);
        assertNull(controller.getSelectedCell());
    }

    @Test
    public void secondClickClearsSelectionEvenWhenMoveIsIllegal() {
        controller.click(50, 50);
        ControllerResult result = controller.click(150, 150);
        assertEquals(ControllerResult.Type.MOVE_REQUESTED, result.getType());
        assertFalse(result.getMoveResult().isAccepted());
        assertNull(controller.getSelectedCell());
    }

    @Test
    public void clickingAnotherFriendlyPieceReplacesSelectionInsteadOfMoving() {
        Board twoFriendlyBoard = BoardParser.parse(Arrays.asList("wR . wK", ". . ."));
        RecordingGameEngine friendlyEngine = new RecordingGameEngine(twoFriendlyBoard);
        Controller friendlyController = new Controller(
            new BoardMapper(100, twoFriendlyBoard.getWidth(), twoFriendlyBoard.getHeight()),
            friendlyEngine, twoFriendlyBoard);

        friendlyController.click(50, 50);   // select wR at (0,0)
        ControllerResult result = friendlyController.click(250, 50); // click wK at (0,2): same color

        assertEquals(ControllerResult.Type.SELECTED, result.getType());
        assertEquals(new Position(0, 2), friendlyController.getSelectedCell());
        assertNull(friendlyEngine.lastSource);
    }

    @Test
    public void clickingAnEnemyPieceStillRequestsAMove() {
        controller.click(50, 50);    // select wR at (0,0)
        controller.click(250, 250);  // click bK at (2,2): enemy piece, straight-line diagonal-free? not reachable in one straight line but still a move request

        assertEquals(new Position(0, 0), engine.lastSource);
        assertEquals(new Position(2, 2), engine.lastDestination);
        assertNull(controller.getSelectedCell());
    }
}
