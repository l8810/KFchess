package game.config;

/** Fixed constants shared across layers, matching the course spec. */
public final class GameConfig {

    private GameConfig() {}

    /** Pixel width/height of a single board square. */
    public static final int CELL_SIZE = 100;

    /** Travel time per one cell of movement (ms). One diagonal step counts as one cell. */
    public static final int PIECE_SPEED_MS_PER_CELL = 1000;

    /** How long a jump keeps a piece airborne before it lands normally. */
    public static final int JUMP_DURATION_MS = 1000;

    /** Cooldown after a jump lands: the piece cannot move or jump again until this elapses. */
    public static final int SHORT_REST_MS = 2000;

    /** Cooldown after a regular move arrives: the piece cannot move or jump again until this elapses. */
    public static final int LONG_REST_MS = 3000;
}
