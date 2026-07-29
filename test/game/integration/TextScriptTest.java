package game.integration;

import game.texttests.ScriptRunner;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Runs every {@code .kfc} script under test/game/integration/scripts through
 * the real command path (BoardParser -> Controller/GameEngine -> BoardPrinter).
 * These are the visible specification of the game's common-route behavior.
 */
public class TextScriptTest {

    private void runScript(String fileName) throws IOException {
        Path path = resolve(fileName);
        String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        new ScriptRunner().run(text);
    }

    private Path resolve(String fileName) {
        Path relative = Paths.get("test", "game", "integration", "scripts", fileName);
        Path dir = Paths.get("").toAbsolutePath();
        for (int i = 0; i < 6 && dir != null; i++) {
            Path candidate = dir.resolve(relative);
            if (Files.exists(candidate)) return candidate;
            dir = dir.getParent();
        }
        throw new IllegalStateException("Could not locate integration script: " + fileName);
    }

    @Test public void boardParsing() throws IOException { runScript("01_board_parsing.kfc"); }
    @Test public void clickToMove() throws IOException { runScript("02_click_to_move.kfc"); }
    @Test public void rookMoves() throws IOException { runScript("03_rook_moves.kfc"); }
    @Test public void invalidMoves() throws IOException { runScript("04_invalid_moves.kfc"); }
    @Test public void capture() throws IOException { runScript("05_capture.kfc"); }
    @Test public void gameOver() throws IOException { runScript("06_game_over.kfc"); }
}
