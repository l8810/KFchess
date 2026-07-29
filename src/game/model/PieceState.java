package game.model;

/**
 * Lifecycle flag for a piece. Carries no path, destination, elapsed time,
 * speed, or interpolation data - those belong to Motion / RealTimeArbiter.
 */
public enum PieceState {
    IDLE,
    MOVING,
    JUMPING,
    SHORT_REST,
    LONG_REST,
    CAPTURED
}
