package game.audio;

import game.bus.EventBus;
import game.engine.GameEndedEvent;
import game.engine.GameStartedEvent;
import game.engine.MoveAcceptedEvent;
import game.engine.PieceCapturedEvent;

/** Wires the four game lifecycle events to distinct short tones. */
public final class SoundTriggerSubscriber {

    private final ToneSynthesizer synth = new ToneSynthesizer();

    public void register(EventBus bus) {
        bus.subscribe(GameStartedEvent.class,   e -> synth.playAsync(880, 150));
        bus.subscribe(MoveAcceptedEvent.class,  e -> synth.playAsync(440, 80));
        bus.subscribe(PieceCapturedEvent.class, e -> synth.playAsync(220, 150));
        bus.subscribe(GameEndedEvent.class,     e -> synth.playAsync(660, 400));
    }
}
