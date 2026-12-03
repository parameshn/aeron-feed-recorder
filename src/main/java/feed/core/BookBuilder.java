package feed.core;

/**
 * Builds a book from a stream that may be joined part way through. The book is
 * valid only after a complete snapshot has been seen, and becomes invalid
 * again if a sequence number is skipped.
 */
public final class BookBuilder {
    private OrderBook book;
    private OrderBook staging;
    private boolean started;
    private int lastSeq;

    public void onTick(Tick t) {
        if (started && t.seq() != lastSeq + 1) {
            book = null;
            staging = null;
        }
        started = true;
        lastSeq = t.seq();

        switch (t.type()) {
            case Tick.SNAPSHOT_BEGIN -> staging = new OrderBook();
            case Tick.SNAPSHOT_LEVEL -> {
                if (staging != null) {
                    staging.set(t.side(), t.price(), t.qty());
                }
            }
            case Tick.SNAPSHOT_END -> {
                if (staging != null) {
                    book = staging;
                    staging = null;
                }
            }
            case Tick.LEVEL -> {
                if (book != null) {
                    book.set(t.side(), t.price(), t.qty());
                }
            }
            case Tick.TRADE -> { }
            default -> throw new IllegalStateException("unknown message type " + t.type());
        }
    }

    /** The current book, or null if no valid book can be built yet. */
    public OrderBook book() {
        return book;
    }
}
