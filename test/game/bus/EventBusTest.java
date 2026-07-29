package game.bus;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class EventBusTest {

    private static final class Ping { }
    private static final class Pong { }

    @Test
    public void deliversToAllSubscribersOfTheSameType() {
        EventBus bus = new EventBus();
        List<Ping> firstSeen = new ArrayList<>();
        List<Ping> secondSeen = new ArrayList<>();
        bus.subscribe(Ping.class, firstSeen::add);
        bus.subscribe(Ping.class, secondSeen::add);

        Ping event = new Ping();
        bus.publish(event);

        assertEquals(1, firstSeen.size());
        assertEquals(1, secondSeen.size());
        assertSame(event, firstSeen.get(0));
        assertSame(event, secondSeen.get(0));
    }

    @Test
    public void doesNotDeliverToSubscribersOfADifferentType() {
        EventBus bus = new EventBus();
        List<Pong> seen = new ArrayList<>();
        bus.subscribe(Pong.class, seen::add);

        bus.publish(new Ping());

        assertEquals(0, seen.size());
    }

    @Test
    public void publishingWithNoSubscribersDoesNotThrow() {
        EventBus bus = new EventBus();
        bus.publish(new Ping());
    }

    @Test
    public void unsubscribeStopsFurtherDelivery() {
        EventBus bus = new EventBus();
        List<Ping> seen = new ArrayList<>();
        java.util.function.Consumer<Ping> handler = seen::add;
        bus.subscribe(Ping.class, handler);
        bus.publish(new Ping());
        bus.unsubscribe(Ping.class, handler);
        bus.publish(new Ping());

        assertEquals(1, seen.size());
    }

    @Test
    public void subscribingDuringDispatchDoesNotThrow() {
        EventBus bus = new EventBus();
        List<Ping> seen = new ArrayList<>();
        bus.subscribe(Ping.class, e -> bus.subscribe(Ping.class, seen::add));

        bus.publish(new Ping());
        bus.publish(new Ping());

        // The handler added during the first publish should have received the second event.
        assertEquals(1, seen.size());
    }

    @Test
    public void unsubscribingDuringDispatchDoesNotThrow() {
        EventBus bus = new EventBus();
        List<Ping> seen = new ArrayList<>();
        java.util.function.Consumer<Ping> self = new java.util.function.Consumer<Ping>() {
            @Override
            public void accept(Ping ping) {
                seen.add(ping);
                bus.unsubscribe(Ping.class, this);
            }
        };
        bus.subscribe(Ping.class, self);

        bus.publish(new Ping());
        bus.publish(new Ping());

        assertEquals(1, seen.size());
    }
}
