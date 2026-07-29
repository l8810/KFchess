package game.server;

import game.bus.EventBus;
import game.engine.GameEngine;
import game.io.BoardParser;
import game.model.Board;
import game.model.PieceColor;
import game.realtime.RealTimeArbiter;
import game.rules.PieceRuleRegistry;
import game.rules.RuleEngine;
import game.server.db.UserRecord;
import game.server.db.UserRepository;
import game.server.elo.EloCalculator;
import game.server.logging.ServerLog;
import game.wire.GameEndedMessage;
import game.wire.GameStartedMessage;
import game.wire.JumpCommand;
import game.wire.MoveCommand;
import game.wire.OpponentReconnectedMessage;
import game.wire.ResignCommand;
import game.wire.ClientCommand;
import game.wire.RoomJoinedMessage;
import game.wire.ServerMessage;
import game.wire.SnapshotMessage;
import game.engine.MoveResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;

/**
 * One game: its own {@link Board}/{@link RuleEngine}/{@link RealTimeArbiter}/
 * {@link GameEngine}, its own two seats plus viewers, and its own tick task on
 * the shared {@link RoomTickScheduler}. Multiple rooms coexist in one JVM simply
 * by each owning one of these.
 */
public final class Room {

    public enum State { WAITING_FOR_OPPONENT, IN_PROGRESS, WAITING_FOR_RECONNECT, FINISHED }

    private static final int TICK_MS = 30;

    private final String id;
    private final String name;
    private final RoomTickScheduler scheduler;
    private final UserRepository userRepository;
    private final Board board;
    private final GameEngine engine;

    private PlayerSession white;
    private PlayerSession black;
    private final List<PlayerSession> viewers = new ArrayList<>();
    private State state = State.WAITING_FOR_OPPONENT;
    private ScheduledFuture<?> tickTask;
    private DisconnectResignTimer disconnectTimer;

    /** Used by tests that don't need ELO/persistence - {@link #finish} just skips rating updates. */
    public Room(String id, String name, RoomTickScheduler scheduler) {
        this(id, name, scheduler, null);
    }

    public Room(String id, String name, RoomTickScheduler scheduler, UserRepository userRepository) {
        this.id = id;
        this.name = name;
        this.scheduler = scheduler;
        this.userRepository = userRepository;
        this.board = BoardParser.parse(standardStartingPosition());
        RuleEngine ruleEngine = new RuleEngine(PieceRuleRegistry.standard());
        RealTimeArbiter arbiter = new RealTimeArbiter(board);
        this.engine = new GameEngine(board, ruleEngine, arbiter, new EventBus());
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public State getState() { return state; }
    public int getBoardHeight() { return board.getHeight(); }
    public GameEngine getEngine() { return engine; }

    /** First joiner seats White; second seats Black and starts the game; everyone after is a Viewer. */
    public synchronized Role seat(PlayerSession session) {
        session.setCurrentRoomId(id);
        if (white == null) {
            white = session;
            session.setRole(Role.WHITE);
            return Role.WHITE;
        }
        if (black == null) {
            black = session;
            session.setRole(Role.BLACK);
            beginGame();
            return Role.BLACK;
        }
        viewers.add(session);
        session.setRole(Role.VIEWER);
        return Role.VIEWER;
    }

    private void beginGame() {
        state = State.IN_PROGRESS;
        engine.start();
        broadcast(new GameStartedMessage());
        tickTask = scheduler.scheduleAtFixedRate(this::tick, 0, TICK_MS);
        ServerLog.LOGGER.info("game started: room=" + id + " white=" + white.getUsername() + " black=" + black.getUsername());
    }

    private void tick() {
        if (state != State.IN_PROGRESS) return;
        engine.wait(TICK_MS);
        broadcast(new SnapshotMessage(engine.snapshot()));
        if (engine.isGameOver()) {
            finish(engine.snapshot().getWinner(), "king_captured");
        }
    }

    /**
     * Gate every incoming command runs through before it ever reaches {@link GameEngine}: the
     * session must be in this room, viewers can't move/resign, and a move's claimed color must
     * match the session's seat.
     */
    public synchronized AuthorizationResult authorize(PlayerSession session, ClientCommand command) {
        if (!id.equals(session.getCurrentRoomId())) return AuthorizationResult.reject("not_in_room");
        if (command instanceof MoveCommand || command instanceof JumpCommand || command instanceof ResignCommand) {
            if (session.getRole() == Role.VIEWER) return AuthorizationResult.reject("viewer_cannot_move");
            if (command instanceof MoveCommand moveCommand && seatColor(session) != moveCommand.getColor()) {
                return AuthorizationResult.reject("wrong_color");
            }
            if (command instanceof JumpCommand jumpCommand && seatColor(session) != jumpCommand.getColor()) {
                return AuthorizationResult.reject("wrong_color");
            }
        }
        return AuthorizationResult.ok();
    }

    /** Caller must have already checked {@link #authorize}. Broadcasts a fresh snapshot on success. */
    public synchronized MoveResult applyMove(MoveCommand command) {
        MoveResult result = engine.requestMove(command.getFrom(), command.getTo());
        if (result.isAccepted()) broadcast(new SnapshotMessage(engine.snapshot()));
        return result;
    }

    /** Caller must have already checked {@link #authorize}. Broadcasts a fresh snapshot on success. */
    public synchronized MoveResult applyJump(JumpCommand command) {
        MoveResult result = engine.requestJump(command.getAt());
        if (result.isAccepted()) broadcast(new SnapshotMessage(engine.snapshot()));
        return result;
    }

    public synchronized void resign(PlayerSession session) {
        PieceColor resigningColor = seatColor(session);
        if (resigningColor == null || state != State.IN_PROGRESS) return;
        PieceColor winner = resigningColor == PieceColor.WHITE ? PieceColor.BLACK : PieceColor.WHITE;
        finish(winner, "resignation");
    }

    /**
     * Ends the game, updates both players' ELO rating (if a {@link UserRepository} was supplied
     * and both seats have an account), and tells every participant. Each seated player is sent
     * their own new rating first and the opponent's second; viewers get no rating info.
     */
    synchronized void finish(PieceColor winner, String reason) {
        if (state == State.FINISHED) return;
        state = State.FINISHED;
        if (tickTask != null) tickTask.cancel(false);

        Integer whiteNewRating = null;
        Integer blackNewRating = null;
        if (winner != null) {
            int[] updated = updateRatings(winner, reason);
            if (updated != null) {
                whiteNewRating = updated[0];
                blackNewRating = updated[1];
            }
        }

        String winnerColor = winner == null ? null : winner.name();
        if (white != null) white.send(new GameEndedMessage(winnerColor, reason, whiteNewRating, blackNewRating));
        if (black != null) black.send(new GameEndedMessage(winnerColor, reason, blackNewRating, whiteNewRating));
        for (PlayerSession viewer : viewers) viewer.send(new GameEndedMessage(winnerColor, reason, null, null));
        ServerLog.LOGGER.info("game ended: room=" + id + " winner=" + winnerColor + " reason=" + reason);
    }

    /** Returns {@code [newWhiteRating, newBlackRating]}, or null if ELO can't be computed (no repo, no accounts, no black seat). */
    private int[] updateRatings(PieceColor winner, String reason) {
        if (userRepository == null || white == null || black == null) return null;
        Optional<UserRecord> whiteRecord = userRepository.findByUsername(white.getUsername());
        Optional<UserRecord> blackRecord = userRepository.findByUsername(black.getUsername());
        if (whiteRecord.isEmpty() || blackRecord.isEmpty()) return null;

        int whiteBefore = whiteRecord.get().getRating();
        int blackBefore = blackRecord.get().getRating();
        int whiteAfter;
        int blackAfter;
        if (winner == PieceColor.WHITE) {
            EloCalculator.Result result = EloCalculator.afterGame(whiteBefore, blackBefore);
            whiteAfter = result.getNewWinnerRating();
            blackAfter = result.getNewLoserRating();
        } else {
            EloCalculator.Result result = EloCalculator.afterGame(blackBefore, whiteBefore);
            blackAfter = result.getNewWinnerRating();
            whiteAfter = result.getNewLoserRating();
        }

        userRepository.updateRating(white.getUsername(), whiteAfter);
        userRepository.updateRating(black.getUsername(), blackAfter);
        userRepository.recordGame(id, white.getUsername(), black.getUsername(),
            winner == PieceColor.WHITE ? white.getUsername() : black.getUsername(),
            reason, whiteBefore, blackBefore, whiteAfter, blackAfter);
        white.setRating(whiteAfter);
        black.setRating(blackAfter);
        return new int[] { whiteAfter, blackAfter };
    }

    /**
     * Called when a session's connection drops. A viewer is simply dropped. A seated player's
     * disconnect mid-game pauses the room ({@link #tick} is a no-op outside IN_PROGRESS) and starts
     * a 20s auto-resign countdown; disconnecting outside IN_PROGRESS (e.g. still WAITING_FOR_OPPONENT,
     * or already FINISHED) has nothing to pause or resign, so it's a no-op beyond the seat itself
     * going quiet.
     *
     * <p>Known limitation: only one {@link DisconnectResignTimer} is tracked at a time. If both
     * seats disconnect within the same 20s window, the first timer is silently replaced - out of
     * scope here, same spirit as {@link GameEngine}'s single-motion-per-instance limitation noted
     * elsewhere in this codebase.
     */
    public synchronized void onDisconnect(PlayerSession session) {
        if (viewers.remove(session)) return;
        PieceColor color = seatColor(session);
        if (color == null || state != State.IN_PROGRESS) return;
        state = State.WAITING_FOR_RECONNECT;
        disconnectTimer = new DisconnectResignTimer(scheduler);
        disconnectTimer.start(this, color);
        ServerLog.LOGGER.info("disconnect countdown started: room=" + id + " color=" + color + " user=" + session.getUsername());
    }

    /** Rebinds the disconnected seat to a new session (matched by username) and cancels the countdown. */
    public synchronized void onReconnect(PlayerSession newSession) {
        if (state != State.WAITING_FOR_RECONNECT) return;
        PieceColor color;
        if (white != null && white.getUsername().equals(newSession.getUsername())) {
            white = newSession;
            color = PieceColor.WHITE;
        } else if (black != null && black.getUsername().equals(newSession.getUsername())) {
            black = newSession;
            color = PieceColor.BLACK;
        } else {
            return;
        }
        newSession.setCurrentRoomId(id);
        newSession.setRole(color == PieceColor.WHITE ? Role.WHITE : Role.BLACK);
        if (disconnectTimer != null) disconnectTimer.cancel();
        state = State.IN_PROGRESS;
        broadcastToOthers(color, new OpponentReconnectedMessage());
        newSession.send(new RoomJoinedMessage(id, color.name()));
        newSession.send(new SnapshotMessage(engine.snapshot()));
        ServerLog.LOGGER.info("disconnect countdown cancelled (reconnected): room=" + id + " user=" + newSession.getUsername());
    }

    /** Called by {@link DisconnectResignTimer} once its 20s countdown reaches zero. */
    synchronized void autoResign(PieceColor disconnectedColor) {
        if (state != State.WAITING_FOR_RECONNECT) return;
        ServerLog.LOGGER.info("disconnect countdown expired, auto-resigning: room=" + id + " color=" + disconnectedColor);
        PieceColor winner = disconnectedColor == PieceColor.WHITE ? PieceColor.BLACK : PieceColor.WHITE;
        finish(winner, "opponent_disconnected");
    }

    public synchronized List<PlayerSession> getViewers() { return Collections.unmodifiableList(viewers); }
    public synchronized PlayerSession getWhite() { return white; }
    public synchronized PlayerSession getBlack() { return black; }

    PieceColor seatColor(PlayerSession session) {
        if (session == white) return PieceColor.WHITE;
        if (session == black) return PieceColor.BLACK;
        return null;
    }

    void broadcast(ServerMessage message) {
        if (white != null) white.send(message);
        if (black != null) black.send(message);
        for (PlayerSession viewer : viewers) viewer.send(message);
    }

    /** Sends to everyone except the seat matching {@code excludeColor} - used so a disconnect countdown reaches the opponent and viewers only. */
    synchronized void broadcastToOthers(PieceColor excludeColor, ServerMessage message) {
        if (white != null && excludeColor != PieceColor.WHITE) white.send(message);
        if (black != null && excludeColor != PieceColor.BLACK) black.send(message);
        for (PlayerSession viewer : viewers) viewer.send(message);
    }

    private static List<String> standardStartingPosition() {
        return Arrays.asList(
            "bR bN bB bQ bK bB bN bR",
            "bP bP bP bP bP bP bP bP",
            ".  .  .  .  .  .  .  .",
            ".  .  .  .  .  .  .  .",
            ".  .  .  .  .  .  .  .",
            ".  .  .  .  .  .  .  .",
            "wP wP wP wP wP wP wP wP",
            "wR wN wB wQ wK wB wN wR"
        );
    }
}
