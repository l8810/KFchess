package game.texttests;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class ScriptParserTest {

    @Test
    public void parsesBoardClickWaitPrintBoard() {
        String script =
            "Board\n" +
            ". wR .\n" +
            ". . .\n" +
            "\n" +
            "click 150 50\n" +
            "wait 1000\n" +
            "print board\n" +
            ". . .\n" +
            ". wR .\n";

        List<ScriptCommand> commands = ScriptParser.parse(script);
        assertEquals(4, commands.size());

        ScriptCommand.Board board = (ScriptCommand.Board) commands.get(0);
        assertEquals(2, board.getLines().size());
        assertEquals(". wR .", board.getLines().get(0));

        ScriptCommand.Click click = (ScriptCommand.Click) commands.get(1);
        assertEquals(150, click.getX());
        assertEquals(50, click.getY());

        ScriptCommand.Wait wait = (ScriptCommand.Wait) commands.get(2);
        assertEquals(1000, wait.getMs());

        ScriptCommand.PrintBoard print = (ScriptCommand.PrintBoard) commands.get(3);
        assertEquals(2, print.getExpectedLines().size());
        assertEquals(". wR .", print.getExpectedLines().get(1));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnrecognizedLine() {
        ScriptParser.parse("frobnicate 1 2");
    }
}
