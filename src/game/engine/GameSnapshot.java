package game.engine;

import game.model.PieceColor;
import game.model.PieceKind;
import game.model.PieceState;

import java.util.Collections;
import java.util.List;

/** Read-only view model for the renderer. Never exposes live Board/Piece objects. */
public final class GameSnapshot {

    /** One piece's drawable state: id, kind, color, pixel position, lifecycle state, animation clock. */
    public static final class PieceView {
        private final String id;
        private final PieceKind kind;
        private final PieceColor color;
        private final int pixelX;
        private final int pixelY;
        private final PieceState state;
        private final long stateElapsedMillis;

        public PieceView(String id, PieceKind kind, PieceColor color, int pixelX, int pixelY,
                          PieceState state, long stateElapsedMillis) {
            this.id = id;
            this.kind = kind;
            this.color = color;
            this.pixelX = pixelX;
            this.pixelY = pixelY;
            this.state = state;
            this.stateElapsedMillis = stateElapsedMillis;
        }

        public String getId() { return id; }
        public PieceKind getKind() { return kind; }
        public PieceColor getColor() { return color; }
        public int getPixelX() { return pixelX; }
        public int getPixelY() { return pixelY; }
        public PieceState getState() { return state; }

        /**
         * Milliseconds since this piece entered its current state, used to pick an
         * animation frame. For a MOVING piece this is exact (time since the motion
         * started). For IDLE, no per-piece "became idle at" timestamp is tracked yet,
         * so this carries the shared game clock instead - correct for a looping
         * animation (same frame math), just not individually phase-offset per piece.
         */
        public long getStateElapsedMillis() { return stateElapsedMillis; }
    }

    private final int boardWidth;
    private final int boardHeight;
    private final List<PieceView> pieces;
    private final Integer selectedRow;
    private final Integer selectedCol;
    private final boolean gameOver;
    private final PieceColor winner;
    private final int whiteScore;
    private final int blackScore;
    private final List<MoveLogEntry> moves;

    public GameSnapshot(int boardWidth, int boardHeight, List<PieceView> pieces,
                         Integer selectedRow, Integer selectedCol, boolean gameOver, PieceColor winner,
                         int whiteScore, int blackScore, List<MoveLogEntry> moves) {
        this.boardWidth = boardWidth;
        this.boardHeight = boardHeight;
        this.pieces = Collections.unmodifiableList(pieces);
        this.selectedRow = selectedRow;
        this.selectedCol = selectedCol;
        this.gameOver = gameOver;
        this.winner = winner;
        this.whiteScore = whiteScore;
        this.blackScore = blackScore;
        this.moves = Collections.unmodifiableList(moves);
    }

    public int getBoardWidth() { return boardWidth; }
    public int getBoardHeight() { return boardHeight; }
    public List<PieceView> getPieces() { return pieces; }
    public Integer getSelectedRow() { return selectedRow; }
    public Integer getSelectedCol() { return selectedCol; }
    public boolean isGameOver() { return gameOver; }

    /** Color of the winning side, or {@code null} while the game is undecided. */
    public PieceColor getWinner() { return winner; }

    /** Sum of the standard values of black pieces white has captured so far. */
    public int getWhiteScore() { return whiteScore; }

    /** Sum of the standard values of white pieces black has captured so far. */
    public int getBlackScore() { return blackScore; }

    /** Every accepted move so far, oldest first. */
    public List<MoveLogEntry> getMoves() { return moves; }

    /** Returns a copy of this snapshot with the given selected cell overlaid. */
    public GameSnapshot withSelection(Integer row, Integer col) {
        return new GameSnapshot(
            boardWidth, boardHeight, pieces, row, col, gameOver, winner, whiteScore, blackScore, moves);
    }
}
