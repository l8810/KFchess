package game.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Owns the logical arrangement of pieces. Knows what exists; does not
 * decide which chess moves are legal (that is PieceRules/RuleEngine), and
 * mutates only after a move has already been validated by the caller.
 */
public final class Board {

    private final int width;
    private final int height;
    private final Map<Position, Piece> occupancy = new HashMap<>();
    private final List<Piece> pieces = new ArrayList<>();
    private final Set<String> ids = new HashSet<>();

    public Board(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }

    public boolean isInBounds(Position pos) {
        return pos.getRow() >= 0 && pos.getRow() < height
            && pos.getCol() >= 0 && pos.getCol() < width;
    }

    /** Adds a piece to its own cell. Rejects out-of-bounds, duplicate occupancy, and duplicate ids. */
    public void addPiece(Piece piece) {
        if (!isInBounds(piece.getCell()))
            throw new IllegalArgumentException("Piece outside board bounds: " + piece.getCell());
        if (occupancy.containsKey(piece.getCell()))
            throw new IllegalStateException("Cell already occupied: " + piece.getCell());
        if (!ids.add(piece.getId()))
            throw new IllegalStateException("Duplicate piece id: " + piece.getId());
        occupancy.put(piece.getCell(), piece);
        pieces.add(piece);
    }

    public void removePiece(Piece piece) {
        occupancy.remove(piece.getCell());
        pieces.remove(piece);
        ids.remove(piece.getId());
    }

    public Piece pieceAt(Position pos) { return occupancy.get(pos); }

    public boolean isEmpty(Position pos) { return !occupancy.containsKey(pos); }

    public List<Piece> getPieces() { return Collections.unmodifiableList(pieces); }

    /**
     * Moves {@code piece} to {@code destination}, assuming legality has already
     * been validated. Removes any occupant at the destination (capture) and
     * returns it, or {@code null} when the destination was empty.
     */
    public Piece movePiece(Piece piece, Position destination) {
        occupancy.remove(piece.getCell());
        Piece captured = occupancy.get(destination);
        if (captured != null) {
            occupancy.remove(destination);
            pieces.remove(captured);
            ids.remove(captured.getId());
            captured.setState(PieceState.CAPTURED);
        }
        occupancy.put(destination, piece);
        piece.setCell(destination);
        return captured;
    }
}
