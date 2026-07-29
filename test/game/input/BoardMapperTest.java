package game.input;

import game.model.Position;
import org.junit.Test;

import static org.junit.Assert.*;

public class BoardMapperTest {

    private final BoardMapper mapper = new BoardMapper(100, 8, 8);

    @Test
    public void xZeroToNinetyNineMapsToColumnZero() {
        assertEquals(0, mapper.pixelToCell(50, 50).getCol());
    }

    @Test
    public void xOneHundredToOneNinetyNineMapsToColumnOne() {
        assertEquals(1, mapper.pixelToCell(150, 50).getCol());
    }

    @Test
    public void yOneHundredToOneNinetyNineMapsToRowOne() {
        assertEquals(1, mapper.pixelToCell(50, 150).getRow());
    }

    @Test
    public void mapsExampleClicksFromSpec() {
        assertEquals(new Position(0, 0), mapper.pixelToCell(50, 50));
        assertEquals(new Position(0, 1), mapper.pixelToCell(150, 50));
        assertEquals(new Position(1, 0), mapper.pixelToCell(50, 150));
    }

    @Test
    public void outsideClickIsRejected() {
        assertNull(mapper.pixelToCell(9999, 9999));
        assertNull(mapper.pixelToCell(-100, 50));
        assertNull(mapper.pixelToCell(50, -100));
    }
}
