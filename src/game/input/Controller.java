package game.input;

import game.engine.GameEngine;
import game.engine.MoveResult;
import game.model.Board;
import game.model.Piece;
import game.model.Position;

/**
 * Translates clicks into game commands. Does not decide chess legality and
 * never mutates the board directly.
 *
 * <p>Selection policy: a click outside the board is ignored when nothing is
 * selected, and cancels the selection (sending no command) when something
 * is selected. The first in-board click on an occupied cell selects it; a
 * first click on an empty cell is ignored. A second in-board click that
 * lands on another piece of the same color replaces the selection instead
 * of requesting a move. Any other second in-board click requests a move
 * and clears the selection, whether or not the move is legal.
 */
public final class Controller {

    private final BoardMapper mapper;
    private final GameEngine engine;
    private final Board board;
    private Position selectedCell;

    public Controller(BoardMapper mapper, GameEngine engine, Board board) {
        this.mapper = mapper;
        this.engine = engine;
        this.board = board;
    }

    public ControllerResult click(int pixelX, int pixelY) {
        Position cell = mapper.pixelToCell(pixelX, pixelY);

        if (cell == null) {
            if (selectedCell != null) {
                selectedCell = null;
                return ControllerResult.selectionCleared();
            }
            return ControllerResult.ignored();
        }

        if (selectedCell == null) {
            if (board.isEmpty(cell)) return ControllerResult.ignored();
            selectedCell = cell;
            return ControllerResult.selected(cell);
        }

        if (isFriendlyPieceAt(cell)) {
            selectedCell = cell;
            return ControllerResult.selected(cell);
        }

        Position source = selectedCell;
        selectedCell = null;
        MoveResult result = engine.requestMove(source, cell);
        return ControllerResult.moveRequested(result);
    }

    /** Right-click handler: jumps the piece at the clicked cell in place, independent of any selection. */
    public ControllerResult jump(int pixelX, int pixelY) {
        Position cell = mapper.pixelToCell(pixelX, pixelY);
        if (cell == null || board.isEmpty(cell)) return ControllerResult.ignored();
        return ControllerResult.jumpRequested(engine.requestJump(cell));
    }

    public Position getSelectedCell() { return selectedCell; }

    private boolean isFriendlyPieceAt(Position cell) {
        Piece destinationPiece = board.pieceAt(cell);
        if (destinationPiece == null) return false;
        Piece selectedPiece = board.pieceAt(selectedCell);
        return selectedPiece != null && destinationPiece.getColor() == selectedPiece.getColor();
    }
}
