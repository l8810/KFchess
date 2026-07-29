package game.view;

import game.bus.EventBus;
import game.engine.GameEndedEvent;
import game.engine.GameStartedEvent;

import java.util.function.Consumer;

/**
 * Hook point for game start/end banners. Deliberately has no AWT/Swing dependency
 * itself - it just forwards a banner string to whatever callback the window owner
 * supplies (e.g. a Swing label setter), keeping the existing renderer classes
 * untouched.
 */
public final class AnimationTriggerSubscriber {

    private final Consumer<String> onBanner;

    public AnimationTriggerSubscriber(Consumer<String> onBanner) {
        this.onBanner = onBanner;
    }

    public void register(EventBus bus) {
        bus.subscribe(GameStartedEvent.class, e -> onBanner.accept("Game Start"));
        bus.subscribe(GameEndedEvent.class, e -> onBanner.accept(e.getWinner() + " Wins!"));
    }
}
