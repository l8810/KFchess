package game.client.input;

import game.client.KfChessClient;
import game.config.GameConfig;
import game.engine.GameSnapshot;
import game.input.BoardMapper;
import game.input.ControllerResult;
import game.model.PieceColor;
import game.model.PieceState;
import game.model.Position;

/**
 * Click state machine mirroring {@link game.input.Controller}'s UX, but with no
 * live Board - only the last {@link GameSnapshot} received from the server. The
 * server is the sole legality authority regardless: this class only decides local
 * select/ignore/clear UI feedback and formats the resulting move as a wire command.
 */
public final class NetworkController {

    private final BoardMapper mapper;
    private final KfChessClient client;
    private final PieceColor myColor;
    private final int boardHeight;
    private Position selectedCell;

    /** {@code myColor} is null for a Viewer, who never selects or moves anything. */
    public NetworkController(BoardMapper mapper, KfChessClient client, PieceColor myColor, int boardHeight) {
        this.mapper = mapper;
        this.client = client;
        this.myColor = myColor;
        this.boardHeight = boardHeight;
    }

    public ControllerResult click(int pixelX, int pixelY) {
        if (myColor == null) return ControllerResult.ignored();

        Position cell = mapper.pixelToCell(pixelX, pixelY);
        if (cell == null) {
            if (selectedCell != null) {
                selectedCell = null;
                return ControllerResult.selectionCleared();
            }
            return ControllerResult.ignored();
        }

        GameSnapshot snapshot = client.getLatestSnapshot();
        if (snapshot == null) return ControllerResult.ignored();

        // Only our own pieces can start a selection. Selecting an enemy piece used to be
        // allowed, and the follow-up click then sent a move stamped with *its* colour -
        // which the server rejects as wrong_color. Since a capture is expressed as
        // "select mine, then click theirs", that made the intuitive click order (target
        // first) fail silently every time.
        if (selectedCell == null) {
            if (!isSelectable(pieceViewAt(snapshot, cell))) return ControllerResult.ignored();
            selectedCell = cell;
            return ControllerResult.selected(cell);
        }

        // Clicking another of our own pieces re-targets the selection - but only if that
        // piece could actually be commanded. A resting one is dropped instead of selected,
        // since moving onto our own square is never legal either way.
        GameSnapshot.PieceView atTarget = pieceViewAt(snapshot, cell);
        if (atTarget != null && atTarget.getColor() == myColor) {
            if (isSelectable(atTarget)) {
                selectedCell = cell;
                return ControllerResult.selected(cell);
            }
            selectedCell = null;
            return ControllerResult.selectionCleared();
        }

        // Re-checked against the *current* snapshot: between selecting and this click the
        // piece may have been captured and the square taken over by an enemy one, which
        // would otherwise produce another wrong_color move.
        GameSnapshot.PieceView atSource = pieceViewAt(snapshot, selectedCell);
        Position source = selectedCell;
        selectedCell = null;
        if (atSource != null && atSource.getColor() == myColor) {
            client.sendMove(atSource.getColor(), atSource.getKind(), source, cell, boardHeight);
        }
        return ControllerResult.selectionCleared();
    }

    /** Right-click handler: jumps the piece at the clicked cell in place, if it's ours. */
    public ControllerResult jump(int pixelX, int pixelY) {
        if (myColor == null) return ControllerResult.ignored();

        Position cell = mapper.pixelToCell(pixelX, pixelY);
        if (cell == null) return ControllerResult.ignored();

        GameSnapshot snapshot = client.getLatestSnapshot();
        if (snapshot == null) return ControllerResult.ignored();

        GameSnapshot.PieceView atCell = pieceViewAt(snapshot, cell);
        if (atCell == null || atCell.getColor() != myColor) return ControllerResult.ignored();

        client.sendJump(atCell.getColor(), atCell.getKind(), cell, boardHeight);
        return ControllerResult.ignored();
    }

    public Position getSelectedCell() { return selectedCell; }

    /**
     * A piece is worth selecting only if it is ours and idle. {@code GameEngine} refuses any
     * command aimed at a piece that is mid-move, airborne, or resting ({@code
     * motion_in_progress}), so highlighting one would promise an action that cannot happen.
     */
    private boolean isSelectable(GameSnapshot.PieceView view) {
        return view != null && view.getColor() == myColor && view.getState() == PieceState.IDLE;
    }

    /**
     * Finds the piece whose current pixel position rounds to {@code cell}. GameSnapshot.PieceView
     * only exposes pixel position (no separate logical cell), so a piece mid-flight is matched to
     * whichever grid cell it's currently closest to. This is only used for local click-selection UX
     * (ignore an empty click, allow re-selecting a friendly piece); the server is the sole legality
     * authority regardless, so an imprecise guess here is harmless - worst case a click is locally
     * ignored, or the server rejects the resulting move.
     */
    private GameSnapshot.PieceView pieceViewAt(GameSnapshot snapshot, Position cell) {
        int cellSize = GameConfig.CELL_SIZE;
        for (GameSnapshot.PieceView view : snapshot.getPieces()) {
            int row = Math.round(view.getPixelY() / (float) cellSize);
            int col = Math.round(view.getPixelX() / (float) cellSize);
            if (row == cell.getRow() && col == cell.getCol()) return view;
        }
        return null;
    }
}
