package game.bus;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Generic synchronous pub/sub bus. Has no knowledge of chess - it is reused as-is
 * on both the server (wired to a live {@code GameEngine}) and the client (fed by
 * {@code ClientSnapshotDiffer}/{@code ClientEventBridge} off wire messages).
 *
 * <p>{@link #publish} runs handlers synchronously, on the caller's thread, in
 * subscription order. Handlers must therefore be fast/non-blocking; slow work
 * (e.g. playing a sound) must hop to its own thread instead of blocking here.
 */
public final class EventBus {

    private final Map<Class<?>, CopyOnWriteArrayList<Consumer<Object>>> subscribers = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public <T> void subscribe(Class<T> eventType, Consumer<T> handler) {
        subscribers
            .computeIfAbsent(eventType, type -> new CopyOnWriteArrayList<>())
            .add((Consumer<Object>) handler);
    }

    @SuppressWarnings("unchecked")
    public <T> void unsubscribe(Class<T> eventType, Consumer<T> handler) {
        List<Consumer<Object>> handlers = subscribers.get(eventType);
        if (handlers != null) handlers.remove(handler);
    }

    public void publish(Object event) {
        List<Consumer<Object>> handlers = subscribers.get(event.getClass());
        if (handlers == null) return;
        for (Consumer<Object> handler : handlers) handler.accept(event);
    }
}
