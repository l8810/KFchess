package game.rules;

import game.model.*;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.*;

public class RookRulesTest {

    private final RookRules rules = new RookRules();

    @Test
    public void movesAcrossEmptyRowAndColumn() {
        Board board = new Board(8, 8);
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(4, 4));
        board.addPiece(rook);
        Set<Position> destinations = rules.legalDestinations(board, rook);
        assertTrue(destinations.contains(new Position(0, 4)));
        assertTrue(destinations.contains(new Position(7, 4)));
        assertTrue(destinations.contains(new Position(4, 0)));
        assertTrue(destinations.contains(new Position(4, 7)));
        assertFalse(destinations.contains(new Position(5, 5)));
    }

    @Test
    public void stopsBeforeFriendlyBlocker() {
        Board board = new Board(8, 8);
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(4, 4));
        Piece blocker = new Piece("p2", PieceColor.WHITE, PieceKind.PAWN, new Position(4, 6));
        board.addPiece(rook);
        board.addPiece(blocker);
        Set<Position> destinations = rules.legalDestinations(board, rook);
        assertTrue(destinations.contains(new Position(4, 5)));
        assertFalse(destinations.contains(new Position(4, 6)));
        assertFalse(destinations.contains(new Position(4, 7)));
    }

    @Test
    public void capturesEnemyBlockerButDoesNotPassIt() {
        Board board = new Board(8, 8);
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(4, 4));
        Piece enemy = new Piece("p2", PieceColor.BLACK, PieceKind.PAWN, new Position(4, 6));
        board.addPiece(rook);
        board.addPiece(enemy);
        Set<Position> destinations = rules.legalDestinations(board, rook);
        assertTrue(destinations.contains(new Position(4, 6)));
        assertFalse(destinations.contains(new Position(4, 7)));
    }

    @Test
    public void cannotMoveDiagonally() {
        Board board = new Board(8, 8);
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(4, 4));
        board.addPiece(rook);
        Set<Position> destinations = rules.legalDestinations(board, rook);
        assertFalse(destinations.contains(new Position(5, 5)));
        assertFalse(destinations.contains(new Position(3, 3)));
    }
}
