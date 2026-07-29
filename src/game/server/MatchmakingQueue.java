package game.server;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Pairs up waiting players within +-100 rating, oldest-queued first; anyone
 * waiting 60s or more without a match is reported as timed out. Pure matching
 * logic only - no messaging, no room creation (that's {@code KfChessServer}'s
 * job, reacting to {@link #tick()}'s result).
 */
public final class MatchmakingQueue {

    private static final int RATING_WINDOW = 100;
    private static final long WAIT_TIMEOUT_MS = 60_000;

    public static final class MatchedPair {
        private final PlayerSession white;
        private final PlayerSession black;

        MatchedPair(PlayerSession white, PlayerSession black) {
            this.white = white;
            this.black = black;
        }

        /** Earlier-queued player becomes White - simplest deterministic rule, small reward for queueing first. */
        public PlayerSession getWhite() { return white; }
        public PlayerSession getBlack() { return black; }
    }

    public static final class TickResult {
        private final List<MatchedPair> matches;
        private final List<PlayerSession> timedOut;

        TickResult(List<MatchedPair> matches, List<PlayerSession> timedOut) {
            this.matches = matches;
            this.timedOut = timedOut;
        }

        public List<MatchedPair> getMatches() { return matches; }
        public List<PlayerSession> getTimedOut() { return timedOut; }
    }

    private static final class Waiting {
        final PlayerSession session;
        final long queuedAt;

        Waiting(PlayerSession session, long queuedAt) {
            this.session = session;
            this.queuedAt = queuedAt;
        }
    }

    private final List<Waiting> waiting = new ArrayList<>();

    public synchronized void enqueue(PlayerSession session) {
        enqueue(session, System.currentTimeMillis());
    }

    /** Package-visible seam so tests can inject a synthetic clock instead of sleeping 60s. */
    synchronized void enqueue(PlayerSession session, long queuedAtMs) {
        waiting.add(new Waiting(session, queuedAtMs));
    }

    public synchronized void cancel(PlayerSession session) {
        waiting.removeIf(w -> w.session == session);
    }

    /** Called periodically (~1s) by the shared scheduler. */
    public synchronized TickResult tick() {
        return tick(System.currentTimeMillis());
    }

    /** Package-visible seam so tests can inject a synthetic clock instead of sleeping 60s. */
    synchronized TickResult tick(long now) {
        waiting.sort(Comparator.comparingLong(w -> w.queuedAt));

        List<MatchedPair> matches = new ArrayList<>();
        Set<Waiting> matched = new HashSet<>();
        for (int i = 0; i < waiting.size(); i++) {
            Waiting a = waiting.get(i);
            if (matched.contains(a)) continue;
            for (int j = i + 1; j < waiting.size(); j++) {
                Waiting b = waiting.get(j);
                if (matched.contains(b)) continue;
                if (Math.abs(a.session.getRating() - b.session.getRating()) <= RATING_WINDOW) {
                    matches.add(new MatchedPair(a.session, b.session));
                    matched.add(a);
                    matched.add(b);
                    break;
                }
            }
        }
        waiting.removeIf(matched::contains);

        List<PlayerSession> timedOut = new ArrayList<>();
        Iterator<Waiting> it = waiting.iterator();
        while (it.hasNext()) {
            Waiting w = it.next();
            if (now - w.queuedAt >= WAIT_TIMEOUT_MS) {
                timedOut.add(w.session);
                it.remove();
            }
        }

        return new TickResult(matches, timedOut);
    }
}
