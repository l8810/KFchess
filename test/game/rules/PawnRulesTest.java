package game.rules;

import game.model.*;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.*;

public class PawnRulesTest {

    private final PawnRules rules = new PawnRules();

    @Test
    public void whitePawnMovesOneRowUpwardIntoEmptySquare() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.WHITE, PieceKind.PAWN, new Position(5, 0));
        board.addPiece(pawn);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertTrue(destinations.contains(new Position(4, 0)));
        assertFalse(destinations.contains(new Position(3, 0)));
    }

    @Test
    public void blackPawnMovesOneRowDownward() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.BLACK, PieceKind.PAWN, new Position(1, 0));
        board.addPiece(pawn);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertTrue(destinations.contains(new Position(2, 0)));
    }

    @Test
    public void pawnCannotAdvanceIntoOccupiedSquare() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.WHITE, PieceKind.PAWN, new Position(6, 0));
        Piece blocker = new Piece("p2", PieceColor.BLACK, PieceKind.PAWN, new Position(5, 0));
        board.addPiece(pawn);
        board.addPiece(blocker);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertFalse(destinations.contains(new Position(5, 0)));
    }

    @Test
    public void pawnCapturesOneDiagonalStepForwardOnly() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.WHITE, PieceKind.PAWN, new Position(6, 3));
        Piece enemy = new Piece("p2", PieceColor.BLACK, PieceKind.PAWN, new Position(5, 4));
        Piece friendly = new Piece("p3", PieceColor.WHITE, PieceKind.PAWN, new Position(5, 2));
        board.addPiece(pawn);
        board.addPiece(enemy);
        board.addPiece(friendly);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertTrue(destinations.contains(new Position(5, 4)));
        assertFalse(destinations.contains(new Position(5, 2)));
    }

    @Test
    public void pawnCannotMoveDiagonallyIntoEmptySquare() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.WHITE, PieceKind.PAWN, new Position(6, 3));
        board.addPiece(pawn);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertFalse(destinations.contains(new Position(5, 4)));
        assertFalse(destinations.contains(new Position(5, 2)));
    }

    @Test
    public void whitePawnOnStartingRankMayAdvanceTwoSquares() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.WHITE, PieceKind.PAWN, new Position(6, 0));
        board.addPiece(pawn);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertTrue(destinations.contains(new Position(4, 0)));
    }

    @Test
    public void blackPawnOnStartingRankMayAdvanceTwoSquares() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.BLACK, PieceKind.PAWN, new Position(1, 0));
        board.addPiece(pawn);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertTrue(destinations.contains(new Position(3, 0)));
    }

    @Test
    public void pawnNotOnStartingRankCannotAdvanceTwoSquares() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.WHITE, PieceKind.PAWN, new Position(5, 0));
        board.addPiece(pawn);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertFalse(destinations.contains(new Position(3, 0)));
    }

    @Test
    public void doubleStepBlockedWhenPathOccupied() {
        Board board = new Board(8, 8);
        Piece pawn = new Piece("p1", PieceColor.WHITE, PieceKind.PAWN, new Position(6, 0));
        Piece blocker = new Piece("p2", PieceColor.BLACK, PieceKind.PAWN, new Position(4, 0));
        board.addPiece(pawn);
        board.addPiece(blocker);
        Set<Position> destinations = rules.legalDestinations(board, pawn);
        assertTrue(destinations.contains(new Position(5, 0)));
        assertFalse(destinations.contains(new Position(4, 0)));
    }
}
