package game.rules;

import game.model.*;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.*;

public class BishopRulesTest {

    private final BishopRules rules = new BishopRules();

    @Test
    public void movesDiagonallyAndNotStraight() {
        Board board = new Board(8, 8);
        Piece bishop = new Piece("p1", PieceColor.WHITE, PieceKind.BISHOP, new Position(4, 4));
        board.addPiece(bishop);
        Set<Position> destinations = rules.legalDestinations(board, bishop);
        assertTrue(destinations.contains(new Position(0, 0)));
        assertTrue(destinations.contains(new Position(7, 7)));
        assertFalse(destinations.contains(new Position(4, 0)));
        assertFalse(destinations.contains(new Position(0, 4)));
    }

    @Test
    public void stopsAtBlocker() {
        Board board = new Board(8, 8);
        Piece bishop = new Piece("p1", PieceColor.WHITE, PieceKind.BISHOP, new Position(4, 4));
        Piece blocker = new Piece("p2", PieceColor.WHITE, PieceKind.PAWN, new Position(6, 6));
        board.addPiece(bishop);
        board.addPiece(blocker);
        Set<Position> destinations = rules.legalDestinations(board, bishop);
        assertTrue(destinations.contains(new Position(5, 5)));
        assertFalse(destinations.contains(new Position(6, 6)));
        assertFalse(destinations.contains(new Position(7, 7)));
    }
}
