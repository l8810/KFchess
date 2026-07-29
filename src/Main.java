import game.config.GameConfig;
import game.engine.GameEngine;
import game.input.BoardMapper;
import game.input.Controller;
import game.io.BoardParseException;
import game.io.BoardParser;
import game.io.BoardPrinter;
import game.model.Board;
import game.model.Position;
import game.realtime.RealTimeArbiter;
import game.rules.PieceRuleRegistry;
import game.rules.RuleEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Headless command-line server. Reads the text protocol (Board:, Commands:,
 * click, wait, print board) from stdin and writes board snapshots to
 * stdout. No GUI, no rendering.
 */
public final class Main {

    private static final String SECTION_BOARD    = "Board:";
    private static final String SECTION_COMMANDS = "Commands:";
    private static final String CMD_CLICK        = "click";
    private static final String CMD_WAIT         = "wait";
    private static final String CMD_JUMP         = "jump";
    private static final String CMD_PRINT_BOARD  = "print board";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        List<String> boardLines = new ArrayList<>();
        boolean inBoardSection = false;

        Board board = null;
        GameEngine engine = null;
        Controller controller = null;
        BoardMapper mapper = null;

        while (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();

            if (line.equals(SECTION_BOARD)) {
                inBoardSection = true;
                boardLines.clear();
                continue;
            }

            if (line.equals(SECTION_COMMANDS)) {
                inBoardSection = false;
                try {
                    board = BoardParser.parse(boardLines);
                    RuleEngine ruleEngine = new RuleEngine(PieceRuleRegistry.standard());
                    RealTimeArbiter arbiter = new RealTimeArbiter(board);
                    engine = new GameEngine(board, ruleEngine, arbiter);
                    mapper = new BoardMapper(GameConfig.CELL_SIZE, board.getWidth(), board.getHeight());
                    controller = new Controller(mapper, engine, board);
                } catch (BoardParseException e) {
                    System.out.println("ERROR " + e.getCode());
                    board = null;
                    engine = null;
                    controller = null;
                    mapper = null;
                }
                continue;
            }

            if (inBoardSection) {
                if (!line.isEmpty()) boardLines.add(line);
                continue;
            }

            if (line.isEmpty() || engine == null) continue;

            if (line.startsWith(CMD_CLICK)) {
                String[] parts = line.split("\\s+");
                controller.click(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
            } else if (line.startsWith(CMD_WAIT)) {
                String[] parts = line.split("\\s+");
                engine.wait(Integer.parseInt(parts[1]));
            } else if (line.startsWith(CMD_JUMP)) {
                String[] parts = line.split("\\s+");
                Position cell = mapper.pixelToCell(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                if (cell != null) engine.requestJump(cell);
            } else if (line.equals(CMD_PRINT_BOARD)) {
                System.out.println(BoardPrinter.print(board));
            }
        }

        scanner.close();
    }
}
