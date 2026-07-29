import game.config.GameConfig;
import game.engine.GameEngine;
import game.engine.GameSnapshot;
import game.input.BoardMapper;
import game.input.Controller;
import game.model.Board;
import game.io.BoardParser;
import game.realtime.RealTimeArbiter;
import game.rules.PieceRuleRegistry;
import game.rules.RuleEngine;
import game.view.AssetLoader;
import game.view.BoardInputListener;
import game.view.BoardPanel;
import game.view.GameLoop;
import game.view.GameSceneRenderer;
import game.view.GameWindow;
import game.view.ImgRenderer;
import game.view.Renderer;

import javax.swing.SwingUtilities;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * Graphical entry point: wires the same engine/rules/realtime stack Main.java
 * uses for the headless text protocol to a Swing window instead of stdin/stdout.
 * Only assembles objects here - no game logic, no drawing.
 */
public final class GuiMain {

    private static final String BOARD_IMAGE_PATH = "assets/images/board.png";
    private static final String PIECES_ROOT_PATH = "assets/images/pieces";
    private static final String DEFAULT_BLACK_NAME = "Black Player";
    private static final String DEFAULT_WHITE_NAME = "White Player";

    public static void main(String[] args) {
        String blackName = args.length > 0 ? args[0] : DEFAULT_BLACK_NAME;
        String whiteName = args.length > 1 ? args[1] : DEFAULT_WHITE_NAME;
        SwingUtilities.invokeLater(() -> start(blackName, whiteName));
    }

    private static void start(String blackName, String whiteName) {
        Board board = BoardParser.parse(standardStartingPosition());
        RuleEngine ruleEngine = new RuleEngine(PieceRuleRegistry.standard());
        RealTimeArbiter arbiter = new RealTimeArbiter(board);
        GameEngine engine = new GameEngine(board, ruleEngine, arbiter);
        BoardMapper mapper = new BoardMapper(GameConfig.CELL_SIZE, board.getWidth(), board.getHeight());
        Controller controller = new Controller(mapper, engine, board);

        AssetLoader assets = new AssetLoader(
            BOARD_IMAGE_PATH, PIECES_ROOT_PATH, board.getWidth(), board.getHeight(), GameConfig.CELL_SIZE);
        Renderer boardRenderer = new ImgRenderer(assets, GameConfig.CELL_SIZE);
        GameSceneRenderer sceneRenderer = new GameSceneRenderer(
            boardRenderer, board.getWidth(), board.getHeight(), GameConfig.CELL_SIZE, blackName, whiteName);

        Supplier<GameSnapshot> snapshotSupplier =
            () -> engine.snapshot().withSelection(selectedRow(controller), selectedCol(controller));

        BoardPanel panel = new BoardPanel(
            sceneRenderer, snapshotSupplier, sceneRenderer.getCanvasWidth(), sceneRenderer.getCanvasHeight());
        panel.addMouseListener(new BoardInputListener(
            controller, sceneRenderer.getBoardOriginX(), sceneRenderer.getBoardOriginY(), panel::repaint));

        GameWindow window = new GameWindow("Kung Fu Chess", panel);
        window.show();

        // Observer: a second, read-only window mirroring the same live game -
        // it shares the renderer and snapshot supplier but has no mouse listener,
        // so it can watch without being able to select or move anything.
        BoardPanel observerPanel = new BoardPanel(
            sceneRenderer, snapshotSupplier, sceneRenderer.getCanvasWidth(), sceneRenderer.getCanvasHeight());
        GameWindow observerWindow = new GameWindow("Kung Fu Chess - Observer", observerPanel, 40);
        observerWindow.show();

        new GameLoop(engine, () -> {
            panel.repaint();
            observerPanel.repaint();
        }).start();
    }

    private static Integer selectedRow(Controller controller) {
        return controller.getSelectedCell() == null ? null : controller.getSelectedCell().getRow();
    }

    private static Integer selectedCol(Controller controller) {
        return controller.getSelectedCell() == null ? null : controller.getSelectedCell().getCol();
    }

    private static List<String> standardStartingPosition() {
        return Arrays.asList(
            "bR bN bB bQ bK bB bN bR",
            "bP bP bP bP bP bP bP bP",
            ".  .  .  .  .  .  .  .",
            ".  .  .  .  .  .  .  .",
            ".  .  .  .  .  .  .  .",
            ".  .  .  .  .  .  .  .",
            "wP wP wP wP wP wP wP wP",
            "wR wN wB wQ wK wB wN wR"
        );
    }
}
