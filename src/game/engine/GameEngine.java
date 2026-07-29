package game.engine;

import game.bus.EventBus;
import game.config.GameConfig;
import game.model.Board;
import game.model.Piece;
import game.model.PieceColor;
import game.model.PieceKind;
import game.model.PieceState;
import game.model.Position;
import game.rules.MoveValidation;
import game.realtime.ArrivalEvent;
import game.realtime.Motion;
import game.realtime.RealTimeArbiter;
import game.rules.MoveValidation;
import game.rules.RuleEngine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Application-service coordinator: the public command boundary used by
 * Controller and TextTestRunner.
 *
 * <p>Contains no piece-specific movement logic, rendering code, input
 * parsing, DSL parsing, or pixel mapping. Coordinates {@link Board},
 * {@link RuleEngine}, and {@link RealTimeArbiter}.
 *
 * <p>Scoring, the move log, and game-over/winner state are not held directly -
 * they are owned by {@link ScoreTracker}/{@link MoveLogger}/{@link GameStatusTracker},
 * which stay in sync purely by subscribing to this engine's {@link EventBus}. This
 * lets other consumers (sound, animation, a networked server broadcasting to
 * clients) react to the same events without being wired into the engine itself.
 */
public class GameEngine {

    private final Board board;
    private final RuleEngine ruleEngine;
    private final RealTimeArbiter arbiter;
    private final EventBus bus;
    private final ScoreTracker scoreTracker;
    private final MoveLogger moveLogger;
    private final GameStatusTracker statusTracker;

    public GameEngine(Board board, RuleEngine ruleEngine, RealTimeArbiter arbiter) {
        this(board, ruleEngine, arbiter, new EventBus());
    }

    public GameEngine(Board board, RuleEngine ruleEngine, RealTimeArbiter arbiter, EventBus bus) {
        this.board = board;
        this.ruleEngine = ruleEngine;
        this.arbiter = arbiter;
        this.bus = bus;
        this.scoreTracker = new ScoreTracker();
        this.moveLogger = new MoveLogger();
        this.statusTracker = new GameStatusTracker();
        scoreTracker.register(bus);
        moveLogger.register(bus);
        statusTracker.register(bus);
    }

    /** The bus this engine publishes to - additional subscribers (sound, logging, ...) attach here. */
    public EventBus getEventBus() { return bus; }

    /** Publishes {@link GameStartedEvent}. Optional: offline/local callers may skip calling this. */
    public void start() {
        bus.publish(new GameStartedEvent());
    }

    /**
     * Rejects when the game is already over. Otherwise delegates legality to
     * {@link RuleEngine}, then requires the piece itself to be idle - a piece
     * already moving, jumping, or resting cannot start another move - before
     * starting a validated motion. Pieces move independently: a different,
     * idle piece may move while this one is still busy.
     */
    public MoveResult requestMove(Position source, Position destination) {
        if (statusTracker.isGameOver()) return MoveResult.rejected(MoveResult.GAME_OVER);

        MoveValidation validation = ruleEngine.validateMove(board, source, destination);
        if (!validation.isValid()) return MoveResult.rejected(validation.getReason());

        Piece piece = board.pieceAt(source);
        if (piece.getState() != PieceState.IDLE) return MoveResult.rejected(MoveResult.MOTION_IN_PROGRESS);

        bus.publish(new MoveAcceptedEvent(buildLogEntry(piece, destination)));
        arbiter.startMotion(piece, source, destination);
        return MoveResult.accepted();
    }

    /**
     * Jumps the piece at {@code cell} in place: rejected when the game is over, the
     * cell is empty, or the piece isn't idle. Otherwise the piece becomes briefly
     * invulnerable there - see {@link game.realtime.RealTimeArbiter#markAirborne}.
     */
    public MoveResult requestJump(Position cell) {
        if (statusTracker.isGameOver()) return MoveResult.rejected(MoveResult.GAME_OVER);

        Piece piece = board.pieceAt(cell);
        if (piece == null) return MoveResult.rejected(MoveValidation.EMPTY_SOURCE);
        if (piece.getState() != PieceState.IDLE) return MoveResult.rejected(MoveResult.MOTION_IN_PROGRESS);

        arbiter.markAirborne(piece);
        return MoveResult.accepted();
    }

    /**
     * Builds a simple "piece letter + destination square" log entry (e.g. "Nf3",
     * "e4", "Bxc6" for a capture). Not full algebraic notation: no check/mate
     * markers and no castling notation, since the engine does not detect either.
     */
    private MoveLogEntry buildLogEntry(Piece piece, Position destination) {
        boolean capture = board.pieceAt(destination) != null;
        String pieceLetter = piece.getKind() == PieceKind.PAWN ? "" : String.valueOf(piece.getKind().getLetter());
        String notation = pieceLetter + (capture ? "x" : "") + squareName(destination);
        return new MoveLogEntry(piece.getColor(), notation, arbiter.getCurrentTime());
    }

    private String squareName(Position position) {
        char file = (char) ('a' + position.getCol());
        int rank = board.getHeight() - position.getRow();
        return "" + file + rank;
    }

    /** Advances simulated time and applies any king-capture and scoring arrival events. */
    public void wait(int ms) {
        List<ArrivalEvent> events = arbiter.advanceTime(ms);
        for (ArrivalEvent event : events) {
            Piece captured = event.getCapturedPiece();
            if (captured != null) {
                int value = PieceValue.of(captured.getKind());
                bus.publish(new PieceCapturedEvent(event.getMovedPiece().getColor(), captured.getKind(), value));
            }
            if (event.isKingCaptured()) {
                bus.publish(new GameEndedEvent(event.getMovedPiece().getColor()));
            }
        }
    }

    public boolean isGameOver() { return statusTracker.isGameOver(); }

    /** Read-only snapshot for the renderer. Selection is not known here; see {@link GameSnapshot#withSelection}. */
    public GameSnapshot snapshot() {
        Map<Piece, Motion> motionByPiece = new HashMap<>();
        for (Motion motion : arbiter.getActiveMotions()) motionByPiece.put(motion.getPiece(), motion);

        int currentTime = arbiter.getCurrentTime();
        List<GameSnapshot.PieceView> views = new ArrayList<>();
        for (Piece piece : board.getPieces()) {
            Motion motion = motionByPiece.get(piece);
            int pixelX;
            int pixelY;
            if (motion != null) {
                double progress = progressOf(motion, currentTime);
                pixelX = interpolate(motion.getSource().getCol(), motion.getDestination().getCol(), progress);
                pixelY = interpolate(motion.getSource().getRow(), motion.getDestination().getRow(), progress);
            } else {
                pixelX = piece.getCell().getCol() * GameConfig.CELL_SIZE;
                pixelY = piece.getCell().getRow() * GameConfig.CELL_SIZE;
            }
            long stateElapsedMillis = currentTime - arbiter.getStateStartTime(piece);
            views.add(new GameSnapshot.PieceView(
                piece.getId(), piece.getKind(), piece.getColor(), pixelX, pixelY, piece.getState(), stateElapsedMillis));
        }
        return new GameSnapshot(
            board.getWidth(), board.getHeight(), views, null, null,
            statusTracker.isGameOver(), statusTracker.getWinner(),
            scoreTracker.getWhiteScore(), scoreTracker.getBlackScore(), new ArrayList<>(moveLogger.getMoves()));
    }

    private static double progressOf(Motion motion, int currentTime) {
        int total = motion.getArrivalTime() - motion.getStartTime();
        if (total <= 0) return 1.0;
        double progress = (currentTime - motion.getStartTime()) / (double) total;
        return Math.max(0.0, Math.min(1.0, progress));
    }

    private static int interpolate(int fromCell, int toCell, double progress) {
        double fromPixel = fromCell * GameConfig.CELL_SIZE;
        double toPixel = toCell * GameConfig.CELL_SIZE;
        return (int) Math.round(fromPixel + (toPixel - fromPixel) * progress);
    }
}
