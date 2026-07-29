package game.rules;

import game.model.*;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.*;

public class QueenRulesTest {

    private final QueenRules rules = new QueenRules();

    @Test
    public void combinesRookAndBishopMovement() {
        Board board = new Board(8, 8);
        Piece queen = new Piece("p1", PieceColor.WHITE, PieceKind.QUEEN, new Position(4, 4));
        board.addPiece(queen);
        Set<Position> destinations = rules.legalDestinations(board, queen);
        assertTrue(destinations.contains(new Position(4, 0)));   // rook-style
        assertTrue(destinations.contains(new Position(0, 4)));   // rook-style
        assertTrue(destinations.contains(new Position(0, 0)));   // bishop-style
        assertTrue(destinations.contains(new Position(7, 7)));   // bishop-style
        assertFalse(destinations.contains(new Position(5, 6)));  // neither straight nor diagonal
    }
}
