package feed.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.NavigableMap;
import java.util.SplittableRandom;

/**
 * Deterministic random market. It opens with a snapshot and repeats one every
 * {@code snapshotEvery} events, so a reader can start from the middle.
 */
public final class SyntheticFeed {
    private static final int DEPTH = 10;
    private static final int MAX_DEPTH = 20;

    private final SplittableRandom random;
    private final int snapshotEvery;
    private final OrderBook book = new OrderBook();
    private final ArrayDeque<Tick> pending = new ArrayDeque<>();
    private long timeNanos;
    private int seq;
    private int eventsSinceSnapshot;

    public SyntheticFeed(long seed, int snapshotEvery, long startTimeNanos) {
        if (snapshotEvery < 1) {
            throw new IllegalArgumentException("snapshotEvery must be at least 1");
        }
        this.random = new SplittableRandom(seed);
        this.snapshotEvery = snapshotEvery;
        this.timeNanos = startTimeNanos;
        for (int i = 0; i < DEPTH; i++) {
            book.set(Tick.BID, 9_999 - i, randomQty());
            book.set(Tick.ASK, 10_001 + i, randomQty());
        }
        queueSnapshot();
    }

    public Tick next() {
        if (pending.isEmpty()) {
            if (eventsSinceSnapshot >= snapshotEvery) {
                queueSnapshot();
            } else {
                eventsSinceSnapshot++;
                timeNanos += 100_000 + random.nextInt(1_800_000);
                if (random.nextInt(5) == 0) {
                    queueTrade();
                } else {
                    queueLevelChange();
                }
            }
        }
        return pending.remove();
    }

    /** True when every queued message has been returned, so {@link #book()} matches the output. */
    public boolean isSettled() {
        return pending.isEmpty();
    }

    public OrderBook book() {
        return book;
    }

    private void queueSnapshot() {
        eventsSinceSnapshot = 0;
        queue(Tick.SNAPSHOT_BEGIN, Tick.BID, 0, 0);
        for (byte side = Tick.BID; side <= Tick.ASK; side++) {
            for (var level : book.side(side).entrySet()) {
                queue(Tick.SNAPSHOT_LEVEL, side, level.getKey(), level.getValue());
            }
        }
        queue(Tick.SNAPSHOT_END, Tick.BID, 0, 0);
    }

    /** An aggressor takes some or all of the best level on one side. */
    private void queueTrade() {
        byte side = randomSide();
        var best = book.side(side).firstEntry();
        long price = best.getKey();
        long available = best.getValue();
        long filled = 1 + random.nextLong(available);
        queue(Tick.TRADE, side, price, filled);
        update(side, price, available - filled);
        replenish(side);
    }

    private void queueLevelChange() {
        byte side = randomSide();
        NavigableMap<Long, Long> levels = book.side(side);
        int towardsMid = side == Tick.BID ? 1 : -1;
        long best = levels.firstKey();
        long opposite = book.side(side == Tick.BID ? Tick.ASK : Tick.BID).firstKey();
        int action = random.nextInt(10);

        if (action < 2 && Math.abs(opposite - best) > 1) {
            update(side, best + towardsMid, randomQty());
        } else if (action < 4 && levels.size() > 1) {
            update(side, randomPrice(levels), 0);
        } else {
            update(side, randomPrice(levels), randomQty());
        }
        if (levels.size() > MAX_DEPTH) {
            update(side, levels.lastKey(), 0);
        }
        replenish(side);
    }

    /** Keeps each side populated by adding levels behind the worst one. */
    private void replenish(byte side) {
        NavigableMap<Long, Long> levels = book.side(side);
        while (levels.size() < DEPTH / 2) {
            long behind = side == Tick.BID ? -1 : 1;
            long worst = levels.isEmpty()
                ? book.side(side == Tick.BID ? Tick.ASK : Tick.BID).firstKey() + behind
                : levels.lastKey();
            update(side, worst + behind, randomQty());
        }
    }

    private long randomPrice(NavigableMap<Long, Long> levels) {
        return new ArrayList<>(levels.keySet()).get(random.nextInt(levels.size()));
    }

    private void update(byte side, long price, long qty) {
        book.set(side, price, qty);
        queue(Tick.LEVEL, side, price, qty);
    }

    private void queue(byte type, byte side, long price, long qty) {
        pending.add(new Tick(type, side, seq++, timeNanos, price, qty));
    }

    private byte randomSide() {
        return random.nextBoolean() ? Tick.BID : Tick.ASK;
    }

    private long randomQty() {
        return 1 + random.nextInt(500);
    }
}
