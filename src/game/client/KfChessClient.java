package game.client;

import game.bus.EventBus;
import game.client.logging.ClientLog;
import game.engine.GameSnapshot;
import game.model.PieceColor;
import game.model.PieceKind;
import game.model.Position;
import game.wire.MessageCodec;
import game.wire.ServerMessage;
import game.wire.SnapshotMessage;
import game.wire.SquareNotation;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import java.net.URI;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * The one WebSocket connection to the server. Keeps the latest {@link GameSnapshot}
 * available for the view layer to poll ({@link #getLatestSnapshot()}), and fans out
 * every decoded message to any listener registered via {@link #addListener}.
 */
public final class KfChessClient extends WebSocketClient {

    private final AtomicReference<GameSnapshot> latestSnapshot = new AtomicReference<>();
    private final List<Consumer<ServerMessage>> listeners = new CopyOnWriteArrayList<>();
    private final EventBus localBus = new EventBus();
    private final ClientSnapshotDiffer differ = new ClientSnapshotDiffer();
    private final ClientEventBridge eventBridge = new ClientEventBridge(localBus);

    public KfChessClient(URI serverUri) {
        super(serverUri);
    }

    /** Local bus fed by {@link ClientSnapshotDiffer}/{@link ClientEventBridge} - sound/animation subscribe here. */
    public EventBus getLocalBus() { return localBus; }

    public GameSnapshot getLatestSnapshot() { return latestSnapshot.get(); }

    public void addListener(Consumer<ServerMessage> listener) { listeners.add(listener); }

    public void sendCommand(String line) {
        if (!line.startsWith("LOGIN") && !line.startsWith("REGISTER")) {
            ClientLog.LOGGER.fine("send: " + line);
        } else {
            ClientLog.LOGGER.fine("send: " + line.split("\\s+")[0] + " (credentials redacted)");
        }
        send(line);
    }

    /** Formats the slide's bare move token, e.g. "WQe2e5". */
    public void sendMove(PieceColor color, PieceKind kind, Position from, Position to, int boardHeight) {
        String token = "" + color.getPrefix() + kind.getLetter()
            + SquareNotation.format(from, boardHeight) + SquareNotation.format(to, boardHeight);
        sendCommand(token);
    }

    /** Formats the bare jump token, e.g. "WQe2". */
    public void sendJump(PieceColor color, PieceKind kind, Position at, int boardHeight) {
        String token = "" + color.getPrefix() + kind.getLetter() + SquareNotation.format(at, boardHeight);
        sendCommand(token);
    }

    @Override
    public void onOpen(ServerHandshake handshakedata) {
        ClientLog.LOGGER.info("connected to " + getURI());
    }

    @Override
    public void onMessage(String message) {
        ServerMessage parsed = MessageCodec.decodeAny(message);
        if (parsed instanceof SnapshotMessage snapshotMessage) {
            latestSnapshot.set(snapshotMessage.getSnapshot());
            differ.onNewSnapshot(snapshotMessage.getSnapshot(), localBus);
        } else {
            ClientLog.LOGGER.fine("received: " + parsed.getType());
        }
        eventBridge.onMessage(parsed);
        for (Consumer<ServerMessage> listener : listeners) listener.accept(parsed);
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        ClientLog.LOGGER.info("connection closed: code=" + code + " reason=" + reason);
    }

    @Override
    public void onError(Exception ex) {
        ClientLog.LOGGER.log(Level.WARNING, "connection error", ex);
    }
}
