package game.io;

import game.model.Board;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class BoardPrinterTest {

    @Test
    public void roundTripsASimpleBoard() {
        String text = "wK . .\n. wR .\n. . bK";
        Board board = BoardParser.parse(Arrays.asList(text.split("\n")));
        assertEquals(text, BoardPrinter.print(board));
    }

    @Test
    public void printsAllEmptyBoard() {
        Board board = BoardParser.parse(Arrays.asList(". . .", ". . ."));
        assertEquals(". . .\n. . .", BoardPrinter.print(board));
    }
}
