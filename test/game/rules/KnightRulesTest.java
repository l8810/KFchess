package game.rules;

import game.model.*;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.*;

public class KnightRulesTest {

    private final KnightRules rules = new KnightRules();

    @Test
    public void jumpsOverBlockers() {
        Board board = new Board(8, 8);
        Piece knight = new Piece("p1", PieceColor.WHITE, PieceKind.KNIGHT, new Position(4, 4));
        Piece blocker1 = new Piece("p2", PieceColor.WHITE, PieceKind.PAWN, new Position(4, 5));
        Piece blocker2 = new Piece("p3", PieceColor.WHITE, PieceKind.PAWN, new Position(3, 4));
        board.addPiece(knight);
        board.addPiece(blocker1);
        board.addPiece(blocker2);
        Set<Position> destinations = rules.legalDestinations(board, knight);
        assertTrue(destinations.contains(new Position(2, 5)));
        assertTrue(destinations.contains(new Position(6, 5)));
        assertTrue(destinations.contains(new Position(2, 3)));
    }

    @Test
    public void excludesFriendlyDestinationAndIncludesEnemyDestination() {
        Board board = new Board(8, 8);
        Piece knight = new Piece("p1", PieceColor.WHITE, PieceKind.KNIGHT, new Position(4, 4));
        Piece friendly = new Piece("p2", PieceColor.WHITE, PieceKind.PAWN, new Position(2, 5));
        Piece enemy = new Piece("p3", PieceColor.BLACK, PieceKind.PAWN, new Position(2, 3));
        board.addPiece(knight);
        board.addPiece(friendly);
        board.addPiece(enemy);
        Set<Position> destinations = rules.legalDestinations(board, knight);
        assertFalse(destinations.contains(new Position(2, 5)));
        assertTrue(destinations.contains(new Position(2, 3)));
    }
}
