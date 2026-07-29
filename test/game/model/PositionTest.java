package game.model;

import org.junit.Test;
import static org.junit.Assert.*;

public class PositionTest {

    @Test
    public void samePositionsAreEqual() {
        assertEquals(new Position(2, 3), new Position(2, 3));
    }

    @Test
    public void differentRowsAreNotEqual() {
        assertNotEquals(new Position(2, 3), new Position(5, 3));
    }

    @Test
    public void differentColsAreNotEqual() {
        assertNotEquals(new Position(2, 3), new Position(2, 7));
    }

    @Test
    public void equalPositionsHaveEqualHashCodes() {
        assertEquals(new Position(4, 1).hashCode(), new Position(4, 1).hashCode());
    }

    @Test
    public void toStringIsReadable() {
        assertEquals("(2,3)", new Position(2, 3).toString());
    }
}
