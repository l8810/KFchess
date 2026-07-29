package game.io;

import game.model.*;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class BoardParserTest {

    @Test
    public void acceptsRectangularBoard() {
        Board board = BoardParser.parse(Arrays.asList(
            "wK . .",
            ". wR .",
            ". . bK"
        ));
        assertEquals(3, board.getWidth());
        assertEquals(3, board.getHeight());
        assertEquals(PieceKind.KING, board.pieceAt(new Position(0, 0)).getKind());
        assertEquals(PieceColor.WHITE, board.pieceAt(new Position(0, 0)).getColor());
        assertEquals(PieceKind.ROOK, board.pieceAt(new Position(1, 1)).getKind());
        assertTrue(board.isEmpty(new Position(0, 1)));
    }

    @Test
    public void inferBoardDimensionsFromText() {
        Board board = BoardParser.parse(Arrays.asList(". . . .", ". . . ."));
        assertEquals(4, board.getWidth());
        assertEquals(2, board.getHeight());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInconsistentRowLength() {
        BoardParser.parse(Arrays.asList("wK . .", ". wR"));
    }

    @Test
    public void rowWidthMismatchHasStableErrorCode() {
        try {
            BoardParser.parse(Arrays.asList("wK . .", ". wR"));
            fail("expected BoardParseException");
        } catch (BoardParseException e) {
            assertEquals(BoardParseException.Code.ROW_WIDTH_MISMATCH, e.getCode());
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsIllegalPieceToken() {
        BoardParser.parse(Collections.singletonList("wX . ."));
    }

    @Test
    public void unknownTokenHasStableErrorCode() {
        try {
            BoardParser.parse(Collections.singletonList("xZ ."));
            fail("expected BoardParseException");
        } catch (BoardParseException e) {
            assertEquals(BoardParseException.Code.UNKNOWN_TOKEN, e.getCode());
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsEmptyBoardText() {
        BoardParser.parse(Collections.emptyList());
    }

    @Test
    public void assignsStablePieceIds() {
        Board board = BoardParser.parse(Arrays.asList("wK bK"));
        assertNotEquals(
            board.pieceAt(new Position(0, 0)).getId(),
            board.pieceAt(new Position(0, 1)).getId());
    }
}
