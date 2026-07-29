package game.texttests;

import java.util.Collections;
import java.util.List;

/** One command from a {@code .kfc} script: Board, click, wait, or print board. */
public abstract class ScriptCommand {

    public static final class Board extends ScriptCommand {
        private final List<String> lines;
        public Board(List<String> lines) { this.lines = Collections.unmodifiableList(lines); }
        public List<String> getLines() { return lines; }
    }

    public static final class Click extends ScriptCommand {
        private final int x;
        private final int y;
        public Click(int x, int y) { this.x = x; this.y = y; }
        public int getX() { return x; }
        public int getY() { return y; }
    }

    public static final class Wait extends ScriptCommand {
        private final int ms;
        public Wait(int ms) { this.ms = ms; }
        public int getMs() { return ms; }
    }

    public static final class PrintBoard extends ScriptCommand {
        private final List<String> expectedLines;
        public PrintBoard(List<String> expectedLines) { this.expectedLines = Collections.unmodifiableList(expectedLines); }
        public List<String> getExpectedLines() { return expectedLines; }
    }
}
