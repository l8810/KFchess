package game.input;

import game.model.Position;

/** Converts pixel coordinates to board cells. The model never sees pixels. */
public final class BoardMapper {

    private final int cellSize;
    private final int boardWidth;
    private final int boardHeight;

    public BoardMapper(int cellSize, int boardWidth, int boardHeight) {
        this.cellSize = cellSize;
        this.boardWidth = boardWidth;
        this.boardHeight = boardHeight;
    }

    /** Returns the mapped cell, or {@code null} when the click falls outside the board. */
    public Position pixelToCell(int x, int y) {
        int col = Math.floorDiv(x, cellSize);
        int row = Math.floorDiv(y, cellSize);
        if (row < 0 || row >= boardHeight || col < 0 || col >= boardWidth) return null;
        return new Position(row, col);
    }
}
