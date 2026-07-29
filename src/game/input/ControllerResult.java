package game.input;

import game.engine.MoveResult;
import game.model.Position;

/** Outcome of a single {@link Controller#click} call. */
public final class ControllerResult {

    public enum Type { IGNORED, SELECTED, SELECTION_CLEARED, MOVE_REQUESTED, JUMP_REQUESTED }

    private final Type type;
    private final Position selectedCell;
    private final MoveResult moveResult;

    private ControllerResult(Type type, Position selectedCell, MoveResult moveResult) {
        this.type = type;
        this.selectedCell = selectedCell;
        this.moveResult = moveResult;
    }

    public static ControllerResult ignored() { return new ControllerResult(Type.IGNORED, null, null); }
    public static ControllerResult selected(Position cell) { return new ControllerResult(Type.SELECTED, cell, null); }
    public static ControllerResult selectionCleared() { return new ControllerResult(Type.SELECTION_CLEARED, null, null); }
    public static ControllerResult moveRequested(MoveResult result) { return new ControllerResult(Type.MOVE_REQUESTED, null, result); }
    public static ControllerResult jumpRequested(MoveResult result) { return new ControllerResult(Type.JUMP_REQUESTED, null, result); }

    public Type getType() { return type; }
    public Position getSelectedCell() { return selectedCell; }
    public MoveResult getMoveResult() { return moveResult; }
}
