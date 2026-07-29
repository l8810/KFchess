package game.texttests;

import game.config.GameConfig;
import game.engine.GameEngine;
import game.input.BoardMapper;
import game.input.Controller;
import game.io.BoardParser;
import game.io.BoardPrinter;
import game.model.Board;
import game.realtime.RealTimeArbiter;
import game.rules.PieceRuleRegistry;
import game.rules.RuleEngine;

import java.util.List;

/**
 * Drives the same public command path a user would: BoardParser to set up
 * the board, Controller for clicks, GameEngine for waits, BoardPrinter for
 * print board. Never bypasses these to call Board.movePiece directly.
 */
public final class ScriptRunner {

    public void run(String scriptText) {
        List<ScriptCommand> commands = ScriptParser.parse(scriptText);

        Board board = null;
        Controller controller = null;
        GameEngine engine = null;

        for (ScriptCommand command : commands) {
            if (command instanceof ScriptCommand.Board) {
                board = BoardParser.parse(((ScriptCommand.Board) command).getLines());
                RuleEngine ruleEngine = new RuleEngine(PieceRuleRegistry.standard());
                RealTimeArbiter arbiter = new RealTimeArbiter(board);
                engine = new GameEngine(board, ruleEngine, arbiter);
                BoardMapper mapper = new BoardMapper(GameConfig.CELL_SIZE, board.getWidth(), board.getHeight());
                controller = new Controller(mapper, engine, board);

            } else if (command instanceof ScriptCommand.Click) {
                ScriptCommand.Click click = (ScriptCommand.Click) command;
                controller.click(click.getX(), click.getY());

            } else if (command instanceof ScriptCommand.Wait) {
                engine.wait(((ScriptCommand.Wait) command).getMs());

            } else if (command instanceof ScriptCommand.PrintBoard) {
                String actual = BoardPrinter.print(board);
                String expected = String.join("\n", ((ScriptCommand.PrintBoard) command).getExpectedLines());
                if (!actual.equals(expected)) {
                    throw new AssertionError("Board mismatch.\nExpected:\n" + expected + "\nActual:\n" + actual);
                }
            }
        }
    }
}
