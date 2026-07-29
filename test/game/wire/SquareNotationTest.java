package game.wire;

import game.model.Position;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SquareNotationTest {

    @Test
    public void parsesE2ToRow6Col4OnAnEightRowBoard() {
        Position pos = SquareNotation.parse("e2", 8);
        assertEquals(6, pos.getRow());
        assertEquals(4, pos.getCol());
    }

    @Test
    public void formatIsInverseOfParse() {
        Position pos = new Position(6, 4);
        assertEquals("e2", SquareNotation.format(pos, 8));
    }

    @Test
    public void roundTripsEveryCornerOfAnEightByEightBoard() {
        int boardHeight = 8;
        String[] corners = { "a1", "a8", "h1", "h8", "e4" };
        for (String square : corners) {
            Position pos = SquareNotation.parse(square, boardHeight);
            assertEquals(square, SquareNotation.format(pos, boardHeight));
        }
    }

    @Test
    public void parseIsCaseInsensitiveOnTheFile() {
        Position lower = SquareNotation.parse("e2", 8);
        Position upper = SquareNotation.parse("E2", 8);
        assertEquals(lower, upper);
    }
}
