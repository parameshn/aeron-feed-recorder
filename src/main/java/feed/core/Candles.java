package feed.core;

import java.util.ArrayList;
import java.util.List;

/** OHLCV candles bucketed by event time. Expects trades in time order. */
public final class Candles {
    public record Candle(long openTimeNanos, long open, long high, long low, long close, long volume, int trades) {
    }

    private final long intervalNanos;
    private final List<Candle> candles = new ArrayList<>();

    public Candles(long intervalNanos) {
        if (intervalNanos <= 0) {
            throw new IllegalArgumentException("interval must be positive");
        }
        this.intervalNanos = intervalNanos;
    }

    public void onTick(Tick t) {
        if (t.type() != Tick.TRADE) {
            return;
        }
        long openTime = Math.floorDiv(t.timeNanos(), intervalNanos) * intervalNanos;
        long price = t.price();
        int last = candles.size() - 1;
        if (last < 0 || candles.get(last).openTimeNanos() != openTime) {
            candles.add(new Candle(openTime, price, price, price, price, t.qty(), 1));
        } else {
            Candle c = candles.get(last);
            candles.set(last, new Candle(openTime, c.open(), Math.max(c.high(), price), Math.min(c.low(), price),
                price, c.volume() + t.qty(), c.trades() + 1));
        }
    }

    public List<Candle> list() {
        return List.copyOf(candles);
    }
}
