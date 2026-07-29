package game.view;

import game.config.GameConfig;
import game.engine.GameSnapshot;
import game.model.PieceColor;
import game.model.PieceState;

import java.awt.Color;

/** Draws board + pieces + selection highlight + game-over caption. Pure function of the snapshot: no game state. */
public final class ImgRenderer implements Renderer {

    /**
     * Selection highlight: a translucent wash over the whole square plus a bright outline
     * and corner brackets. A thin outline alone (what this used to be) was easy to lose
     * against the board's own high-contrast checks, and the scene is scaled down before it
     * reaches the screen, which thins it further.
     */
    // Warm, deliberately not the cyan used by the cooldown curtain below: "I picked this"
    // and "this one cannot move yet" must stay tellable apart at a glance.
    private static final Color SELECTION_COLOR = new Color(0xF5, 0xB7, 0x3C, 240);
    private static final Color SELECTION_FILL_COLOR = new Color(0xF5, 0xB7, 0x3C, 45);

    /**
     * Dark ring drawn outside the gold one. Gold alone disappears into a white square at
     * the ~0.67 display scale the client renders at; pairing it with a dark edge keeps the
     * outline readable on either colour.
     */
    private static final Color SELECTION_EDGE_COLOR = new Color(20, 20, 26, 190);
    private static final int SELECTION_EDGE_THICKNESS = 2;
    private static final int SELECTION_THICKNESS = 3;
    private static final int SELECTION_BRACKET_THICKNESS = 4;

    /** Game-over card. Sizes are fractions of the board so they hold for any cell size. */
    private static final Color GAME_OVER_DIM_COLOR = new Color(0x0E, 0x11, 0x17, 205);
    private static final Color GAME_OVER_CARD_COLOR = new Color(0x18, 0x1D, 0x27, 250);
    private static final int GAME_OVER_CARD_BORDER = 1;
    private static final float GAME_OVER_TITLE_SIZE = 2.7f;
    private static final float GAME_OVER_SUBTITLE_SIZE = 1.0f;

    /** Accent rule above the winner caption - the card's only piece of colour besides the text. */
    private static final int GAME_OVER_RULE_WIDTH = 46;
    private static final int GAME_OVER_RULE_HEIGHT = 3;

    /**
     * Cooldown overlay: a translucent curtain that drains away as the rest timer counts down,
     * like a sand timer. Cyan reads clearly against both black and white squares - a near-black
     * tint (tried first) all but vanished on the dark squares.
     */
    private static final Color COOLDOWN_OVERLAY_COLOR = new Color(0, 210, 255, 130);

    /** Brighter line marking the exact fill level, so the remaining-time boundary reads crisply. */
    private static final Color COOLDOWN_LEVEL_LINE_COLOR = new Color(190, 250, 255, 230);
    private static final int COOLDOWN_LEVEL_LINE_THICKNESS = 3;

    private final AssetLoader assets;
    private final int cellSize;
    private final int pieceInset;

    public ImgRenderer(AssetLoader assets, int cellSize) {
        this.assets = assets;
        this.cellSize = cellSize;
        this.pieceInset = (cellSize - assets.getPieceSize()) / 2;
    }

    @Override
    public Img render(GameSnapshot snapshot) {
        Img canvas = assets.freshBoardCanvas();

        for (GameSnapshot.PieceView piece : snapshot.getPieces()) {
            Img frame = assets.frameFor(piece.getKind(), piece.getColor(), piece.getState(), piece.getStateElapsedMillis());
            frame.drawOn(canvas, piece.getPixelX() + pieceInset, piece.getPixelY() + pieceInset);
            drawCooldownOverlay(canvas, piece);
        }

        drawSelection(canvas, snapshot);
        if (snapshot.isGameOver()) drawGameOver(canvas, snapshot);

        return canvas;
    }

    /**
     * While a piece rests (after landing a jump or a move), covers its square with a
     * translucent curtain sized to the time still left - full at the start of the rest,
     * draining away from the top as the timer counts down, empty exactly when the piece
     * becomes movable again.
     */
    private void drawCooldownOverlay(Img canvas, GameSnapshot.PieceView piece) {
        int totalMs = restDurationFor(piece.getState());
        if (totalMs <= 0) return;

        double remaining = 1.0 - Math.min(1.0, piece.getStateElapsedMillis() / (double) totalMs);
        if (remaining <= 0) return;

        int height = (int) Math.round(cellSize * remaining);
        int x = piece.getPixelX();
        int y = piece.getPixelY() + (cellSize - height);
        canvas.fillRect(x, y, cellSize, height, COOLDOWN_OVERLAY_COLOR);

        int lineThickness = Math.min(COOLDOWN_LEVEL_LINE_THICKNESS, height);
        canvas.fillRect(x, y, cellSize, lineThickness, COOLDOWN_LEVEL_LINE_COLOR);
    }

    private static int restDurationFor(PieceState state) {
        if (state == PieceState.SHORT_REST) return GameConfig.SHORT_REST_MS;
        if (state == PieceState.LONG_REST) return GameConfig.LONG_REST_MS;
        return 0;
    }

    private void drawSelection(Img canvas, GameSnapshot snapshot) {
        Integer row = snapshot.getSelectedRow();
        Integer col = snapshot.getSelectedCol();
        if (row == null || col == null) return;

        int x = col * cellSize;
        int y = row * cellSize;

        canvas.fillRect(x, y, cellSize, cellSize, SELECTION_FILL_COLOR);
        canvas.drawRect(x + 1, y + 1, cellSize - 2, cellSize - 2, SELECTION_EDGE_COLOR, SELECTION_EDGE_THICKNESS);
        canvas.drawRect(x + SELECTION_EDGE_THICKNESS, y + SELECTION_EDGE_THICKNESS,
            cellSize - 2 * SELECTION_EDGE_THICKNESS, cellSize - 2 * SELECTION_EDGE_THICKNESS,
            SELECTION_COLOR, SELECTION_THICKNESS);
        drawCornerBrackets(canvas, x, y);
    }

    /** Short arms in each corner - reads as a deliberate target rather than a stray outline. */
    private void drawCornerBrackets(Img canvas, int x, int y) {
        int arm = cellSize / 5;
        int t = SELECTION_BRACKET_THICKNESS;
        int far = cellSize - t;

        for (int dx : new int[] {0, cellSize - arm}) {
            canvas.fillRect(x + dx, y, arm, t, SELECTION_COLOR);
            canvas.fillRect(x + dx, y + far, arm, t, SELECTION_COLOR);
        }
        for (int dy : new int[] {0, cellSize - arm}) {
            canvas.fillRect(x, y + dy, t, arm, SELECTION_COLOR);
            canvas.fillRect(x + far, y + dy, t, arm, SELECTION_COLOR);
        }
    }

    /**
     * End-of-game card: dims the board, then centres a bordered panel carrying the result.
     * Replaces a single line of red text that sat directly on the pieces and was hard to
     * read against them.
     */
    private void drawGameOver(Img canvas, GameSnapshot snapshot) {
        int boardWidth = snapshot.getBoardWidth() * cellSize;
        int boardHeight = snapshot.getBoardHeight() * cellSize;

        canvas.fillRect(0, 0, boardWidth, boardHeight, GAME_OVER_DIM_COLOR);

        PieceColor winner = snapshot.getWinner();
        String title = winner == null ? "DRAW" : winner + " WINS";
        String subtitle = winner == null ? "GAME OVER" : "THE KING HAS FALLEN";

        int cardWidth = (int) Math.round(boardWidth * 0.66);
        int cardHeight = (int) Math.round(boardHeight * 0.26);
        int cardX = (boardWidth - cardWidth) / 2;
        int cardY = (boardHeight - cardHeight) / 2;

        canvas.fillRoundRect(cardX, cardY, cardWidth, cardHeight, Theme.CARD_ARC, GAME_OVER_CARD_COLOR);
        canvas.drawRoundRect(cardX, cardY, cardWidth, cardHeight, Theme.CARD_ARC,
            Theme.BORDER, GAME_OVER_CARD_BORDER);

        int ruleY = cardY + (int) Math.round(cardHeight * 0.26);
        canvas.fillRoundRect((boardWidth - GAME_OVER_RULE_WIDTH) / 2, ruleY,
            GAME_OVER_RULE_WIDTH, GAME_OVER_RULE_HEIGHT, GAME_OVER_RULE_HEIGHT, Theme.ACCENT);

        int titleY = cardY + (int) Math.round(cardHeight * 0.60);
        canvas.putText(title, centredX(canvas, title, GAME_OVER_TITLE_SIZE, boardWidth), titleY,
            GAME_OVER_TITLE_SIZE, Theme.TEXT, 2);

        int subtitleY = titleY + (int) Math.round(cardHeight * 0.24);
        canvas.putText(subtitle, centredX(canvas, subtitle, GAME_OVER_SUBTITLE_SIZE, boardWidth), subtitleY,
            GAME_OVER_SUBTITLE_SIZE, Theme.TEXT_MUTED, 1);
    }

    private static int centredX(Img canvas, String text, float fontSize, int availableWidth) {
        return Math.max(0, (availableWidth - canvas.textWidth(text, fontSize)) / 2);
    }
}
