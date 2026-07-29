package game.model;

import org.junit.Test;
import static org.junit.Assert.*;

public class BoardTest {

    @Test
    public void dimensionsAreInferredCorrectly() {
        Board board = new Board(3, 5);
        assertEquals(3, board.getWidth());
        assertEquals(5, board.getHeight());
    }

    @Test
    public void emptyCellReturnsNoPiece() {
        Board board = new Board(3, 3);
        assertNull(board.pieceAt(new Position(1, 1)));
        assertTrue(board.isEmpty(new Position(1, 1)));
    }

    @Test
    public void occupiedCellReturnsCorrectPiece() {
        Board board = new Board(3, 3);
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(0, 0));
        board.addPiece(rook);
        assertSame(rook, board.pieceAt(new Position(0, 0)));
        assertFalse(board.isEmpty(new Position(0, 0)));
    }

    @Test(expected = IllegalStateException.class)
    public void addingTwoPiecesToSameCellFails() {
        Board board = new Board(3, 3);
        board.addPiece(new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(0, 0)));
        board.addPiece(new Piece("p2", PieceColor.BLACK, PieceKind.KNIGHT, new Position(0, 0)));
    }

    @Test(expected = IllegalStateException.class)
    public void addingDuplicateIdFails() {
        Board board = new Board(3, 3);
        board.addPiece(new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(0, 0)));
        board.addPiece(new Piece("p1", PieceColor.BLACK, PieceKind.KNIGHT, new Position(1, 1)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void addingPieceOutsideBoundsFails() {
        Board board = new Board(3, 3);
        board.addPiece(new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(5, 5)));
    }

    @Test
    public void movingPieceUpdatesSourceAndDestination() {
        Board board = new Board(3, 3);
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(0, 0));
        board.addPiece(rook);
        Piece captured = board.movePiece(rook, new Position(0, 2));
        assertNull(captured);
        assertTrue(board.isEmpty(new Position(0, 0)));
        assertSame(rook, board.pieceAt(new Position(0, 2)));
        assertEquals(new Position(0, 2), rook.getCell());
    }

    @Test
    public void movingOntoEnemyCapturesAndReturnsIt() {
        Board board = new Board(3, 3);
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(0, 0));
        Piece knight = new Piece("p2", PieceColor.BLACK, PieceKind.KNIGHT, new Position(0, 2));
        board.addPiece(rook);
        board.addPiece(knight);
        Piece captured = board.movePiece(rook, new Position(0, 2));
        assertSame(knight, captured);
        assertEquals(PieceState.CAPTURED, knight.getState());
        assertSame(rook, board.pieceAt(new Position(0, 2)));
        assertEquals(1, board.getPieces().size());
    }

    @Test
    public void removingPieceClearsItsCell() {
        Board board = new Board(3, 3);
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(0, 0));
        board.addPiece(rook);
        board.removePiece(rook);
        assertTrue(board.isEmpty(new Position(0, 0)));
        assertEquals(0, board.getPieces().size());
    }
}
