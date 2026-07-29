package game.model;

import org.junit.Test;
import static org.junit.Assert.*;

public class PieceTest {

    @Test
    public void tokenCombinesColorPrefixAndKindLetter() {
        Piece rook = new Piece("p1", PieceColor.WHITE, PieceKind.ROOK, new Position(0, 0));
        assertEquals("wR", rook.token());
    }

    @Test
    public void startsIdle() {
        Piece pawn = new Piece("p1", PieceColor.BLACK, PieceKind.PAWN, new Position(1, 0));
        assertEquals(PieceState.IDLE, pawn.getState());
    }

    @Test
    public void stateBecomesMovingAndCapturedWithoutStoringTimingData() {
        Piece pawn = new Piece("p1", PieceColor.BLACK, PieceKind.PAWN, new Position(1, 0));
        pawn.setState(PieceState.MOVING);
        assertEquals(PieceState.MOVING, pawn.getState());
        pawn.setState(PieceState.CAPTURED);
        assertEquals(PieceState.CAPTURED, pawn.getState());
    }

    @Test
    public void cellCanBeUpdated() {
        Piece pawn = new Piece("p1", PieceColor.WHITE, PieceKind.PAWN, new Position(6, 0));
        pawn.setCell(new Position(5, 0));
        assertEquals(new Position(5, 0), pawn.getCell());
    }
}
