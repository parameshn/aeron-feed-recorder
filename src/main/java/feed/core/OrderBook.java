package feed.core;

import java.util.Comparator;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/** Price-level (L2) order book. The first key on each side is the best price. */
public final class OrderBook {
    private final NavigableMap<Long, Long> bids = new TreeMap<>(Comparator.reverseOrder());
    private final NavigableMap<Long, Long> asks = new TreeMap<>();

    public NavigableMap<Long, Long> side(byte side) {
        return side == Tick.BID ? bids : asks;
    }

    public void set(byte side, long price, long qty) {
        if (qty == 0) {
            side(side).remove(price);
        } else {
            side(side).put(price, qty);
        }
    }

    public String format(int depth) {
        StringBuilder out = new StringBuilder(String.format("%12s %12s | %-12s %-12s%n", "bid qty", "bid", "ask", "ask qty"));
        var bid = bids.entrySet().iterator();
        var ask = asks.entrySet().iterator();
        for (int i = 0; i < depth && (bid.hasNext() || ask.hasNext()); i++) {
            Map.Entry<Long, Long> b = bid.hasNext() ? bid.next() : null;
            Map.Entry<Long, Long> a = ask.hasNext() ? ask.next() : null;
            out.append(String.format("%12s %12s | %-12s %-12s%n",
                b == null ? "" : b.getValue(), b == null ? "" : b.getKey(),
                a == null ? "" : a.getKey(), a == null ? "" : a.getValue()));
        }
        return out.toString();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof OrderBook other && bids.equals(other.bids) && asks.equals(other.asks);
    }

    @Override
    public int hashCode() {
        return 31 * bids.hashCode() + asks.hashCode();
    }
}
