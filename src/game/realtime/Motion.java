package game.realtime;

import game.model.Piece;
import game.model.Position;

/** A piece currently travelling from one square to another. Read-only. */
public final class Motion {

    private final Piece piece;
    private final Position source;
    private final Position destination;
    private final int startTime;
    private final int arrivalTime;

    public Motion(Piece piece, Position source, Position destination, int startTime, int arrivalTime) {
        this.piece = piece;
        this.source = source;
        this.destination = destination;
        this.startTime = startTime;
        this.arrivalTime = arrivalTime;
    }

    public Piece getPiece() { return piece; }
    public Position getSource() { return source; }
    public Position getDestination() { return destination; }
    public int getStartTime() { return startTime; }
    public int getArrivalTime() { return arrivalTime; }

    public boolean hasArrived(int currentTime) { return currentTime >= arrivalTime; }
}
