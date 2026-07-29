package game.rules;

import game.io.BoardParser;
import game.model.Board;
import game.model.Position;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class RuleEngineTest {

    private RuleEngine ruleEngine;
    private Board board;

    @Before
    public void setUp() {
        ruleEngine = new RuleEngine(PieceRuleRegistry.standard());
        board = BoardParser.parse(Arrays.asList(
            "wR wN . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            "wK . . . . . . bK"
        ));
    }

    @Test
    public void rejectsMoveOutsideBoard() {
        MoveValidation result = ruleEngine.validateMove(board, new Position(0, 0), new Position(-1, 0));
        assertFalse(result.isValid());
        assertEquals(MoveValidation.OUTSIDE_BOARD, result.getReason());
    }

    @Test
    public void rejectsMoveFromEmptyCell() {
        MoveValidation result = ruleEngine.validateMove(board, new Position(3, 3), new Position(3, 4));
        assertFalse(result.isValid());
        assertEquals(MoveValidation.EMPTY_SOURCE, result.getReason());
    }

    @Test
    public void rejectsMoveToFriendlyOccupiedDestination() {
        MoveValidation result = ruleEngine.validateMove(board, new Position(0, 0), new Position(0, 1));
        assertFalse(result.isValid());
        assertEquals(MoveValidation.FRIENDLY_DESTINATION, result.getReason());
    }

    @Test
    public void rejectsIllegalPieceMove() {
        MoveValidation result = ruleEngine.validateMove(board, new Position(0, 0), new Position(1, 1));
        assertFalse(result.isValid());
        assertEquals(MoveValidation.ILLEGAL_PIECE_MOVE, result.getReason());
    }

    @Test
    public void acceptsLegalMove() {
        MoveValidation result = ruleEngine.validateMove(board, new Position(0, 0), new Position(6, 0));
        assertTrue(result.isValid());
        assertEquals(MoveValidation.OK, result.getReason());
    }

    @Test
    public void doesNotMutateBoard() {
        ruleEngine.validateMove(board, new Position(0, 0), new Position(6, 0));
        assertNotNull(board.pieceAt(new Position(0, 0)));
        assertNull(board.pieceAt(new Position(6, 0)));
    }
}
