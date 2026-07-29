package game.server;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class MatchmakingQueueTest {

    private PlayerSession sessionWithRating(int rating) {
        PlayerSession session = new PlayerSession(new FakeWebSocket());
        session.setRating(rating);
        return session;
    }

    @Test
    public void pairsTwoPlayersWithinTheRatingWindowEarlierQueuedIsWhite() {
        MatchmakingQueue queue = new MatchmakingQueue();
        PlayerSession first = sessionWithRating(1200);
        PlayerSession second = sessionWithRating(1250);
        queue.enqueue(first);
        queue.enqueue(second);

        MatchmakingQueue.TickResult result = queue.tick(1000L);

        assertEquals(1, result.getMatches().size());
        MatchmakingQueue.MatchedPair pair = result.getMatches().get(0);
        assertSame(first, pair.getWhite());
        assertSame(second, pair.getBlack());
        assertTrue(result.getTimedOut().isEmpty());
    }

    @Test
    public void doesNotPairPlayersOutsideTheRatingWindow() {
        MatchmakingQueue queue = new MatchmakingQueue();
        queue.enqueue(sessionWithRating(1200));
        queue.enqueue(sessionWithRating(1350));

        MatchmakingQueue.TickResult result = queue.tick(1000L);

        assertTrue(result.getMatches().isEmpty());
    }

    @Test
    public void reportsALoneWaitingSessionAsTimedOutAfterSixtySeconds() {
        MatchmakingQueue queue = new MatchmakingQueue();
        PlayerSession session = sessionWithRating(1200);
        queue.enqueue(session, 0L);

        MatchmakingQueue.TickResult early = queue.tick(59_000L);
        assertTrue(early.getTimedOut().isEmpty());

        MatchmakingQueue.TickResult late = queue.tick(60_001L);
        assertEquals(1, late.getTimedOut().size());
        assertSame(session, late.getTimedOut().get(0));
    }

    @Test
    public void cancelRemovesASessionFromTheQueue() {
        MatchmakingQueue queue = new MatchmakingQueue();
        PlayerSession session = sessionWithRating(1200);
        queue.enqueue(session, 0L);
        queue.cancel(session);

        MatchmakingQueue.TickResult result = queue.tick(70_000L);

        assertTrue(result.getMatches().isEmpty());
        assertTrue(result.getTimedOut().isEmpty());
    }
}
