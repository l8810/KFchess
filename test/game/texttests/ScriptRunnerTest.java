package game.texttests;

import org.junit.Test;

public class ScriptRunnerTest {

    @Test
    public void runsBoardAndPrintBoardWithoutMismatch() {
        String script =
            "Board\n" +
            ". . .\n" +
            ". wK .\n" +
            ". . .\n" +
            "\n" +
            "print board\n" +
            ". . .\n" +
            ". wK .\n" +
            ". . .\n";
        new ScriptRunner().run(script);
    }

    @Test(expected = AssertionError.class)
    public void throwsOnBoardMismatch() {
        String script =
            "Board\n" +
            ". . .\n" +
            ". wK .\n" +
            ". . .\n" +
            "\n" +
            "print board\n" +
            ". . .\n" +
            ". wQ .\n" +
            ". . .\n";
        new ScriptRunner().run(script);
    }

    @Test
    public void runsClickAndWaitThroughRealCommandPath() {
        String script =
            "Board\n" +
            ". wR .\n" +
            ". . .\n" +
            ". . bK\n" +
            "\n" +
            "click 150 50\n" +
            "click 150 250\n" +
            "wait 2000\n" +
            "print board\n" +
            ". . .\n" +
            ". . .\n" +
            ". wR bK\n";
        new ScriptRunner().run(script);
    }
}
