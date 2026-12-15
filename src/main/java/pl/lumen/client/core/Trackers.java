package pl.lumen.client.core;

import java.util.Random;

/** Small stateful helpers: click pacing, combo counting and session statistics. */
public final class Trackers {
    private Trackers() {}

    /** Paces clicks at a clicks-per-second rate, with jitter. Driven by an external clock. */
    public static final class Clicker {
        private final Random random;
        private long nextAt;
        public Clicker(Random random) { this.random = random; }

        public boolean ready(long now, double minCps, double maxCps) {
            if (now < nextAt) return false;
            double lo = Math.max(0.1, Math.min(minCps, maxCps));
            double hi = Math.max(lo, Math.max(minCps, maxCps));
            double cps = lo + random.nextDouble() * (hi - lo);
            nextAt = now + Math.round(1000.0 / cps);
            return true;
        }

        public void reset() { nextAt = 0; }
    }

    /** Consecutive hits; broken by taking damage or by a pause. */
    public static final class Combo {
        private int count;
        private long lastHit;
        private int best;

        public void hit(long now, long timeoutMs) {
            count = now - lastHit <= timeoutMs ? count + 1 : 1;
            lastHit = now;
            best = Math.max(best, count);
        }

        public void damaged() { count = 0; }

        public int count(long now, long timeoutMs) {
            return now - lastHit <= timeoutMs ? count : 0;
        }

        public int best() { return best; }
    }

    public static final class Session {
        public final long started;
        public int attacks, deaths, kills, blocksBroken, damageTaken;
        public double distance;
        public Session(long started) { this.started = started; }

        public static String duration(long ms) {
            long s = Math.max(0, ms / 1000);
            return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                    : String.format("%d:%02d", s / 60, s % 60);
        }
    }
}
