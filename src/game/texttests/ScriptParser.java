package game.texttests;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses the four-command text DSL: {@code Board}, {@code click x y},
 * {@code wait ms}, {@code print board}. Any other line is an error.
 */
public final class ScriptParser {

    private static final String KEYWORD_BOARD = "Board";
    private static final String KEYWORD_CLICK = "click";
    private static final String KEYWORD_WAIT = "wait";
    private static final String KEYWORD_PRINT_BOARD = "print board";

    private ScriptParser() {}

    public static List<ScriptCommand> parse(String text) {
        List<ScriptCommand> commands = new ArrayList<>();
        String[] rawLines = text.split("\r?\n", -1);

        int i = 0;
        while (i < rawLines.length) {
            String line = rawLines[i].trim();
            if (line.isEmpty()) { i++; continue; }

            if (line.equals(KEYWORD_BOARD)) {
                List<String> rows = new ArrayList<>();
                i++;
                while (i < rawLines.length && !rawLines[i].trim().isEmpty()) {
                    rows.add(rawLines[i].trim());
                    i++;
                }
                commands.add(new ScriptCommand.Board(rows));
                continue;
            }

            if (line.startsWith(KEYWORD_CLICK)) {
                String[] parts = line.split("\\s+");
                commands.add(new ScriptCommand.Click(Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
                i++;
                continue;
            }

            if (line.startsWith(KEYWORD_WAIT)) {
                String[] parts = line.split("\\s+");
                commands.add(new ScriptCommand.Wait(Integer.parseInt(parts[1])));
                i++;
                continue;
            }

            if (line.equals(KEYWORD_PRINT_BOARD)) {
                List<String> expected = new ArrayList<>();
                i++;
                while (i < rawLines.length && !rawLines[i].trim().isEmpty()) {
                    expected.add(rawLines[i].trim());
                    i++;
                }
                commands.add(new ScriptCommand.PrintBoard(expected));
                continue;
            }

            throw new IllegalArgumentException("Unrecognized script line: '" + line + "'");
        }
        return commands;
    }
}
