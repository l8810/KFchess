import game.audio.SoundTriggerSubscriber;
import game.client.KfChessClient;
import game.client.NetworkGameLoop;
import game.client.input.NetworkBoardInputListener;
import game.client.input.NetworkController;
import game.client.ui.GameBanner;
import game.client.ui.HomeWindow;
import game.client.ui.LoginPrompt;
import game.client.ui.ResignButton;
import game.client.ui.RoomDialog;
import game.client.ui.ServerErrorReporter;
import game.client.ui.Styles;
import game.config.GameConfig;
import game.engine.GameSnapshot;
import game.input.BoardMapper;
import game.model.PieceColor;
import game.model.Position;
import game.view.AnimationTriggerSubscriber;
import game.view.AssetLoader;
import game.view.BoardPanel;
import game.view.DisplayScale;
import game.view.GameSceneRenderer;
import game.view.GameWindow;
import game.view.ImgRenderer;
import game.view.Renderer;
import game.view.Theme;
import game.wire.LoginResultMessage;
import game.wire.OpponentDisconnectedMessage;
import game.wire.OpponentReconnectedMessage;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.net.URI;
import java.util.Collections;
import java.util.Scanner;

/**
 * Networked client entry point: connects to ServerMain over WebSocket, logs in
 * via the console (not a GUI dialog - matches the course spec), then shows the
 * Home screen (Play / Room) and finally a Swing game window driven entirely by
 * snapshots pushed from the server.
 */
public final class ClientMain {

    private static final String BOARD_IMAGE_PATH = "assets/images/board.png";
    private static final String PIECES_ROOT_PATH = "assets/images/pieces";
    private static final int BOARD_WIDTH = 8;
    private static final int BOARD_HEIGHT = 8;

    /**
     * Room left for the frame's own decoration (title bar and borders) plus the
     * banner/Resign strip above the board, none of which is part of the scene canvas.
     * Approximate on purpose - erring high just leaves a small margin around the board.
     */
    private static final int WINDOW_CHROME_WIDTH = 24;
    private static final int WINDOW_CHROME_HEIGHT = 90;

    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;

        KfChessClient client = new KfChessClient(new URI("ws://" + host + ":" + port));
        client.connectBlocking();

        Scanner console = new Scanner(System.in);
        LoginResultMessage login = LoginPrompt.run(client, console);

        SwingUtilities.invokeLater(() -> showHome(client, login.getUsername(), login.getRating()));
    }

    private static void showHome(KfChessClient client, String username, int rating) {
        HomeWindow home = new HomeWindow(
            client, username, rating,
            (roomId, role) -> buildGameWindow(client, colorOf(role), username, roomId, role),
            () -> new RoomDialog(client).showDialog());
        home.show();
    }

    private static PieceColor colorOf(String role) {
        if ("WHITE".equals(role)) return PieceColor.WHITE;
        if ("BLACK".equals(role)) return PieceColor.BLACK;
        return null;
    }

    private static void buildGameWindow(KfChessClient client, PieceColor myColor, String username, String roomId, String role) {
        BoardMapper mapper = new BoardMapper(GameConfig.CELL_SIZE, BOARD_WIDTH, BOARD_HEIGHT);
        NetworkController controller = new NetworkController(mapper, client, myColor, BOARD_HEIGHT);

        AssetLoader assets = new AssetLoader(
            BOARD_IMAGE_PATH, PIECES_ROOT_PATH, BOARD_WIDTH, BOARD_HEIGHT, GameConfig.CELL_SIZE);
        Renderer boardRenderer = new ImgRenderer(assets, GameConfig.CELL_SIZE);
        GameSceneRenderer sceneRenderer = new GameSceneRenderer(
            boardRenderer, BOARD_WIDTH, BOARD_HEIGHT, GameConfig.CELL_SIZE, "Black", "White");

        // The scene is composed at GameConfig.CELL_SIZE (the wire unit the server shares)
        // and only shrunk for display, so the board fits screens smaller than its authored
        // ~1276x886. The panel and the input listener must be given the same factor.
        double scale = DisplayScale.fitToScreen(
            sceneRenderer.getCanvasWidth(), sceneRenderer.getCanvasHeight(),
            WINDOW_CHROME_WIDTH, WINDOW_CHROME_HEIGHT);

        BoardPanel panel = new BoardPanel(
            sceneRenderer, () -> viewFor(client, controller),
            sceneRenderer.getCanvasWidth(), sceneRenderer.getCanvasHeight(), scale);
        panel.addMouseListener(new NetworkBoardInputListener(
            controller, sceneRenderer.getBoardOriginX(), sceneRenderer.getBoardOriginY(), panel::repaint, scale));

        GameBanner banner = new GameBanner();
        new AnimationTriggerSubscriber(banner::setBannerText).register(client.getLocalBus());
        new SoundTriggerSubscriber().register(client.getLocalBus());
        new ServerErrorReporter(banner).register(client);
        client.addListener(message -> {
            if (message instanceof OpponentDisconnectedMessage disconnected) {
                banner.setBannerText("Opponent disconnected - auto-resign in " + disconnected.getSecondsLeft() + "s");
            } else if (message instanceof OpponentReconnectedMessage) {
                banner.setBannerText(" ");
            }
        });

        // Banner and Resign share the top strip. The board canvas is ~886px tall and
        // the window is fixed-size (GameWindow calls setResizable(false)), so on a
        // screen shorter than that the bottom edge - and anything placed below the
        // board - is simply unreachable. Above the board is the only always-visible
        // place for a control.
        JPanel topBar = Styles.page(new JPanel(new BorderLayout()));
        topBar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        topBar.add(banner, BorderLayout.CENTER);

        // Viewers (myColor == null) get no Resign button - the server rejects RESIGN
        // from a Viewer seat, so showing the control would only produce an error.
        //
        // WEST, not EAST: the packed window (~1292px with borders) is wider than a
        // 1280px screen, and GameWindow clamps its x to 0 rather than centering a
        // window it cannot fit - so the right edge is the part that falls off.
        if (myColor != null) {
            topBar.add(new ResignButton(client), BorderLayout.WEST);
        }

        JPanel container = Styles.page(new JPanel(new BorderLayout()));
        container.add(topBar, BorderLayout.NORTH);
        container.add(panel, BorderLayout.CENTER);

        GameWindow window = new GameWindow(
            "Kung Fu Chess - Room " + roomId + " - " + username + " (" + role + ")", container);
        window.show();

        new NetworkGameLoop(panel::repaint).start();
    }

    /**
     * The server's snapshot always carries a null selection - {@code GameEngine} has no
     * idea which square any particular client has clicked, and the two players in a room
     * select different things. So the highlight is overlaid here from the controller's own
     * state, the same way the offline {@code GuiMain} does it. Without this the selection
     * is simply never drawn in a networked game.
     */
    private static GameSnapshot viewFor(KfChessClient client, NetworkController controller) {
        GameSnapshot snapshot = snapshotOrEmpty(client);
        Position selected = controller.getSelectedCell();
        return selected == null ? snapshot : snapshot.withSelection(selected.getRow(), selected.getCol());
    }

    private static GameSnapshot snapshotOrEmpty(KfChessClient client) {
        GameSnapshot snapshot = client.getLatestSnapshot();
        if (snapshot != null) return snapshot;
        return new GameSnapshot(
            BOARD_WIDTH, BOARD_HEIGHT, Collections.emptyList(), null, null, false, null, 0, 0, Collections.emptyList());
    }
}
