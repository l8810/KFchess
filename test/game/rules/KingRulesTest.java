package game.rules;

import game.model.*;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.*;

public class KingRulesTest {

    private final KingRules rules = new KingRules();

    @Test
    public void movesOneCellOnlyInAnyDirection() {
        Board board = new Board(8, 8);
        Piece king = new Piece("p1", PieceColor.WHITE, PieceKind.KING, new Position(4, 4));
        board.addPiece(king);
        Set<Position> destinations = rules.legalDestinations(board, king);
        assertEquals(8, destinations.size());
        assertTrue(destinations.contains(new Position(3, 3)));
        assertTrue(destinations.contains(new Position(5, 5)));
        assertFalse(destinations.contains(new Position(2, 4)));
        assertFalse(destinations.contains(new Position(4, 4)));
    }
}
