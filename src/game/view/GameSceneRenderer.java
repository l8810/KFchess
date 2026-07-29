package game.view;

import game.engine.GameSnapshot;
import game.engine.MoveLogEntry;
import game.model.PieceColor;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Composes the full window picture around the board: title bar, a player card on each
 * side (colour swatch, name, score, and a Time/Move table), and coordinate labels.
 *
 * <p>The board itself is still delegated to a plain {@link ImgRenderer}; this class only
 * lays it out inside the bigger scene. All colours come from {@link Theme} so the Swing
 * windows around this canvas can match it exactly.
 */
public final class GameSceneRenderer implements Renderer {

    private static final int TITLE_HEIGHT = 52;
    private static final int BOARD_MARGIN = 22;
    private static final int PANEL_WIDTH = 236;
    private static final int PANEL_PADDING = 16;
    private static final int BOTTOM_MARGIN = 18;

    private static final int CARD_PADDING = 16;
    private static final int SWATCH_SIZE = 13;
    private static final int TABLE_HEADER_HEIGHT = 26;
    private static final int TABLE_ROW_HEIGHT = 21;

    private static final float TITLE_SIZE = 1.55f;
    private static final float LABEL_SIZE = 1.05f;
    private static final float NAME_SIZE = 0.92f;
    private static final float SCORE_SIZE = 1.9f;
    private static final float TABLE_SIZE = 0.82f;
    private static final float COORD_SIZE = 0.85f;

    /** Frame drawn just outside the board, so it reads as a seated object rather than a hole. */
    private static final int BOARD_FRAME_THICKNESS = 3;

    private final Renderer boardRenderer;
    private final int cellSize;
    private final int boardWidthPx;
    private final int boardHeightPx;
    private final int boardOriginX;
    private final int boardOriginY;
    private final int canvasWidth;
    private final int canvasHeight;
    private final String blackPlayerName;
    private final String whitePlayerName;

    public GameSceneRenderer(Renderer boardRenderer, int boardWidthCells, int boardHeightCells, int cellSize,
                              String blackPlayerName, String whitePlayerName) {
        this.boardRenderer = boardRenderer;
        this.cellSize = cellSize;
        this.boardWidthPx = boardWidthCells * cellSize;
        this.boardHeightPx = boardHeightCells * cellSize;
        this.boardOriginX = PANEL_WIDTH + BOARD_MARGIN;
        this.boardOriginY = TITLE_HEIGHT + BOARD_MARGIN;
        this.canvasWidth = PANEL_WIDTH * 2 + BOARD_MARGIN * 2 + boardWidthPx;
        this.canvasHeight = TITLE_HEIGHT + BOARD_MARGIN * 2 + boardHeightPx + BOTTOM_MARGIN;
        this.blackPlayerName = blackPlayerName;
        this.whitePlayerName = whitePlayerName;
    }

    public int getCanvasWidth() { return canvasWidth; }
    public int getCanvasHeight() { return canvasHeight; }

    /** Pixel offset of the board's top-left corner inside the full scene - input handling needs this. */
    public int getBoardOriginX() { return boardOriginX; }
    public int getBoardOriginY() { return boardOriginY; }

    @Override
    public Img render(GameSnapshot snapshot) {
        Img scene = Img.blank(canvasWidth, canvasHeight, Theme.BACKGROUND);

        drawTitleBar(scene);
        drawPlayerCard(scene, "BLACK", blackPlayerName, PieceColor.BLACK, snapshot.getBlackScore(), snapshot.getMoves());
        drawPlayerCard(scene, "WHITE", whitePlayerName, PieceColor.WHITE, snapshot.getWhiteScore(), snapshot.getMoves());
        drawCoordinateLabels(scene);
        drawBoardFrame(scene);

        Img board = boardRenderer.render(snapshot);
        board.drawOn(scene, boardOriginX, boardOriginY);

        return scene;
    }

    private void drawTitleBar(Img scene) {
        scene.fillRect(0, 0, canvasWidth, TITLE_HEIGHT, Theme.SURFACE);
        scene.fillRect(0, TITLE_HEIGHT - 1, canvasWidth, 1, Theme.BORDER);

        String title = "KUNG FU CHESS";
        int x = (canvasWidth - scene.textWidth(title, TITLE_SIZE)) / 2;
        scene.putText(title, x, TITLE_HEIGHT / 2 + 7, TITLE_SIZE, Theme.ACCENT, 1);
    }

    /** Thin accent rule under the board plus a hairline frame, tying the board to the cards. */
    private void drawBoardFrame(Img scene) {
        int t = BOARD_FRAME_THICKNESS;
        scene.fillRect(boardOriginX - t, boardOriginY - t, boardWidthPx + 2 * t, boardHeightPx + 2 * t, Theme.BORDER);
    }

    private void drawPlayerCard(Img scene, String label, String playerName, PieceColor color, int score,
                                 List<MoveLogEntry> allMoves) {
        boolean leftSide = color == PieceColor.BLACK;
        int panelX = leftSide ? 0 : boardOriginX + boardWidthPx + BOARD_MARGIN;

        int cardX = panelX + PANEL_PADDING;
        int cardY = boardOriginY;
        int cardWidth = PANEL_WIDTH - 2 * PANEL_PADDING;
        int cardHeight = boardHeightPx;

        scene.fillRoundRect(cardX, cardY, cardWidth, cardHeight, Theme.CARD_ARC, Theme.SURFACE);
        scene.drawRoundRect(cardX, cardY, cardWidth, cardHeight, Theme.CARD_ARC, Theme.BORDER, 1);

        int contentX = cardX + CARD_PADDING;
        int contentWidth = cardWidth - 2 * CARD_PADDING;
        int y = cardY + CARD_PADDING;

        // Swatch + side label on one line.
        Color swatch = color == PieceColor.WHITE ? Theme.SWATCH_WHITE : Theme.SWATCH_BLACK;
        scene.fillRoundRect(contentX, y + 3, SWATCH_SIZE, SWATCH_SIZE, SWATCH_SIZE, swatch);
        scene.drawRoundRect(contentX, y + 3, SWATCH_SIZE, SWATCH_SIZE, SWATCH_SIZE, Theme.BORDER, 1);
        scene.putText(label, contentX + SWATCH_SIZE + 9, y + SWATCH_SIZE + 1, LABEL_SIZE, Theme.TEXT, 1);

        y += 30;
        scene.putText(playerName, contentX, y, NAME_SIZE, Theme.TEXT_MUTED, 1);

        y += 34;
        scene.putText(String.valueOf(score), contentX, y, SCORE_SIZE, Theme.ACCENT_WARM, 1);
        scene.putText("captured", contentX + scene.textWidth(String.valueOf(score), SCORE_SIZE) + 9, y,
            NAME_SIZE, Theme.TEXT_MUTED, 1);

        y += 18;
        scene.fillRect(contentX, y, contentWidth, 1, Theme.BORDER);

        y += 16;
        drawMoveTable(scene, contentX, contentWidth, y, cardY + cardHeight - CARD_PADDING,
            movesFor(allMoves, color));
    }

    /**
     * Time/Move table: a header strip, then as many of the most recent rows as fit before
     * {@code bottomLimit}, oldest first. Alternate rows get a faint wash so long lists stay
     * scannable.
     */
    private void drawMoveTable(Img scene, int contentX, int contentWidth, int startY, int bottomLimit,
                                List<MoveLogEntry> moves) {
        int moveColumnX = contentX + contentWidth / 2 + 6;

        scene.fillRoundRect(contentX, startY, contentWidth, TABLE_HEADER_HEIGHT, 7, Theme.SURFACE_ALT);
        scene.putText("TIME", contentX + 9, startY + 17, TABLE_SIZE, Theme.TEXT_MUTED, 1);
        scene.putText("MOVE", moveColumnX, startY + 17, TABLE_SIZE, Theme.TEXT_MUTED, 1);

        int rowsTop = startY + TABLE_HEADER_HEIGHT + 4;
        int maxRows = Math.max(0, (bottomLimit - rowsTop) / TABLE_ROW_HEIGHT);
        int firstVisible = Math.max(0, moves.size() - maxRows);

        int y = rowsTop;
        for (int i = firstVisible; i < moves.size(); i++) {
            MoveLogEntry entry = moves.get(i);
            if ((i - firstVisible) % 2 == 1) {
                scene.fillRect(contentX, y, contentWidth, TABLE_ROW_HEIGHT, Theme.SURFACE_ALT);
            }
            scene.putText(formatTime(entry.getElapsedMillis()), contentX + 9, y + 15, TABLE_SIZE, Theme.TEXT_MUTED, 1);
            scene.putText(entry.getNotation(), moveColumnX, y + 15, TABLE_SIZE, Theme.TEXT, 1);
            y += TABLE_ROW_HEIGHT;
        }
    }

    private static List<MoveLogEntry> movesFor(List<MoveLogEntry> allMoves, PieceColor color) {
        List<MoveLogEntry> filtered = new ArrayList<>();
        for (MoveLogEntry entry : allMoves) {
            if (entry.getColor() == color) filtered.add(entry);
        }
        return filtered;
    }

    private static String formatTime(int elapsedMillis) {
        int minutes = elapsedMillis / 60_000;
        int seconds = (elapsedMillis / 1000) % 60;
        int millis = elapsedMillis % 1000;
        return String.format("%02d:%02d.%03d", minutes, seconds, millis);
    }

    private void drawCoordinateLabels(Img scene) {
        int columns = boardWidthPx / cellSize;
        int rows = boardHeightPx / cellSize;

        for (int col = 0; col < columns; col++) {
            String file = String.valueOf((char) ('a' + col));
            int x = boardOriginX + col * cellSize + (cellSize - scene.textWidth(file, COORD_SIZE)) / 2;
            scene.putText(file, x, boardOriginY - 9, COORD_SIZE, Theme.TEXT_MUTED, 1);
            scene.putText(file, x, boardOriginY + boardHeightPx + 18, COORD_SIZE, Theme.TEXT_MUTED, 1);
        }

        for (int row = 0; row < rows; row++) {
            String rank = String.valueOf(rows - row);
            int y = boardOriginY + row * cellSize + cellSize / 2 + 4;
            int width = scene.textWidth(rank, COORD_SIZE);
            scene.putText(rank, boardOriginX - 10 - width, y, COORD_SIZE, Theme.TEXT_MUTED, 1);
            scene.putText(rank, boardOriginX + boardWidthPx + 10, y, COORD_SIZE, Theme.TEXT_MUTED, 1);
        }
    }
}
