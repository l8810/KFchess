package game.realtime;

import game.config.GameConfig;
import game.model.Board;
import game.model.Piece;
import game.model.PieceColor;
import game.model.PieceKind;
import game.model.PieceState;
import game.model.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Owns active {@link Motion}s and simulated time. Receives only already
 * validated move commands. Board occupancy changes only on arrival -
 * a moving piece stays logically on its source cell until then.
 *
 * <p>Every piece moves and rests independently: many pieces (either side) can
 * be mid-motion or mid-rest at once. The only per-piece rule is that a piece
 * must be {@link PieceState#IDLE} to start a new move or jump.
 *
 * <p>Airborne (jumping) pieces are tracked separately from normal motions and
 * expire on their own after {@link GameConfig#JUMP_DURATION_MS}. Landing from
 * a move or a jump does not return a piece straight to idle: it enters a rest
 * state first ({@link PieceState#LONG_REST} after a move, {@link
 * PieceState#SHORT_REST} after a jump) and only becomes idle once that rest
 * timer elapses too.
 */
public final class RealTimeArbiter {

    private final Board board;
    private final List<Motion> activeMotions = new ArrayList<>();
    private final List<Motion> airborneMotions = new ArrayList<>();
    private final List<Motion> restTimers = new ArrayList<>();
    private final Map<Piece, Integer> stateEnteredAt = new HashMap<>();
    private int currentTime = 0;

    public RealTimeArbiter(Board board) {
        this.board = board;
    }

    public boolean hasActiveMotion() { return !activeMotions.isEmpty(); }

    public List<Motion> getActiveMotions() { return Collections.unmodifiableList(activeMotions); }

    public int getCurrentTime() { return currentTime; }

    /** Simulated time at which {@code piece} entered its current state; 0 if never tracked (still its initial idle). */
    public int getStateStartTime(Piece piece) { return stateEnteredAt.getOrDefault(piece, 0); }

    public void startMotion(Piece piece, Position source, Position destination) {
        int cells = chebyshevDistance(source, destination);
        int arrivalTime = currentTime + cells * GameConfig.PIECE_SPEED_MS_PER_CELL;
        activeMotions.add(new Motion(piece, source, destination, currentTime, arrivalTime));
        enterState(piece, PieceState.MOVING, currentTime);
    }

    /**
     * Marks an idle piece as airborne for {@link GameConfig#JUMP_DURATION_MS}.
     * A piece that isn't idle cannot jump. While airborne, any piece whose
     * motion arrives at this cell is destroyed instead of capturing it; if
     * nothing arrives before the jump window ends, the piece lands normally
     * (same cell) and enters {@link PieceState#SHORT_REST}.
     */
    public void markAirborne(Piece piece) {
        if (piece.getState() != PieceState.IDLE) return;
        Position cell = piece.getCell();
        airborneMotions.add(new Motion(piece, cell, cell, currentTime, currentTime + GameConfig.JUMP_DURATION_MS));
        enterState(piece, PieceState.JUMPING, currentTime);
    }

    /** Advances simulated time and resolves any motions, jump windows, or rest timers that have completed. */
    public List<ArrivalEvent> advanceTime(int ms) {
        currentTime += ms;
        List<ArrivalEvent> events = new ArrayList<>();

        // Real-motion arrivals are resolved before jump expirations so that a
        // collision at the exact moment a jump would expire still counts.
        Iterator<Motion> it = activeMotions.iterator();
        while (it.hasNext()) {
            Motion motion = it.next();
            if (motion.hasArrived(currentTime)) {
                events.add(resolveArrival(motion));
                it.remove();
            }
        }

        Iterator<Motion> jumpIt = airborneMotions.iterator();
        while (jumpIt.hasNext()) {
            Motion jump = jumpIt.next();
            if (jump.hasArrived(currentTime)) {
                events.add(resolveJumpExpiration(jump));
                jumpIt.remove();
            }
        }

        Iterator<Motion> restIt = restTimers.iterator();
        while (restIt.hasNext()) {
            Motion rest = restIt.next();
            if (rest.hasArrived(currentTime)) {
                ArrivalEvent event = resolveRestExpiration(rest);
                if (event != null) events.add(event);
                restIt.remove();
            }
        }

        return events;
    }

    private ArrivalEvent resolveArrival(Motion motion) {
        Piece piece = motion.getPiece();
        Piece defender = board.pieceAt(motion.getDestination());

        if (defender != null && defender != piece && isAirborne(defender)) {
            board.removePiece(piece);
            piece.setState(PieceState.CAPTURED);
            return new ArrivalEvent(piece, null, false);
        }

        Piece captured = board.movePiece(piece, motion.getDestination());
        promoteIfPawnReachedFarRank(piece);
        enterState(piece, PieceState.LONG_REST, motion.getArrivalTime());
        restTimers.add(new Motion(piece, piece.getCell(), piece.getCell(),
            motion.getArrivalTime(), motion.getArrivalTime() + GameConfig.LONG_REST_MS));
        boolean kingCaptured = captured != null && captured.getKind() == PieceKind.KING;
        return new ArrivalEvent(piece, captured, kingCaptured);
    }

    private ArrivalEvent resolveJumpExpiration(Motion jump) {
        Piece piece = jump.getPiece();
        if (piece.getState() == PieceState.JUMPING) {
            enterState(piece, PieceState.SHORT_REST, jump.getArrivalTime());
            restTimers.add(new Motion(piece, piece.getCell(), piece.getCell(),
                jump.getArrivalTime(), jump.getArrivalTime() + GameConfig.SHORT_REST_MS));
        }
        return new ArrivalEvent(piece, null, false);
    }

    /** Returns null (no event) if the piece was captured before its rest timer expired. */
    private ArrivalEvent resolveRestExpiration(Motion rest) {
        Piece piece = rest.getPiece();
        if (piece.getState() != PieceState.SHORT_REST && piece.getState() != PieceState.LONG_REST) return null;
        enterState(piece, PieceState.IDLE, rest.getArrivalTime());
        return new ArrivalEvent(piece, null, false);
    }

    private void enterState(Piece piece, PieceState state, int time) {
        piece.setState(state);
        stateEnteredAt.put(piece, time);
    }

    private boolean isAirborne(Piece piece) {
        for (Motion jump : airborneMotions) {
            if (jump.getPiece() == piece) return true;
        }
        return false;
    }

    private void promoteIfPawnReachedFarRank(Piece piece) {
        if (piece.getKind() != PieceKind.PAWN) return;
        int farRow = piece.getColor() == PieceColor.WHITE ? 0 : board.getHeight() - 1;
        if (piece.getCell().getRow() == farRow) piece.setKind(PieceKind.QUEEN);
    }

    private static int chebyshevDistance(Position a, Position b) {
        return Math.max(Math.abs(a.getRow() - b.getRow()), Math.abs(a.getCol() - b.getCol()));
    }
}
