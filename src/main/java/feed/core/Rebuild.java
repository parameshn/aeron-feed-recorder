package feed.core;

import java.util.List;

/** Answers "what did the market look like at position P" from a recorded stream. */
public final class Rebuild {
    /** Enough to contain a complete snapshot at the publisher's default interval. */
    public static final long DEFAULT_WINDOW = 128 * 1024;

    /**
     * @param position the frame boundary actually used
     * @param book     null if no complete snapshot precedes the position
     * @param readFrom where the successful replay started
     */
    public record BookAt(long position, OrderBook book, long readFrom) {
    }

    public record CandleRange(long from, long to, List<Candles.Candle> candles) {
    }

    /** Rounds down to a frame boundary and clamps to the recorded range. */
    public static long alignDown(PositionedLog log, long position, long end) {
        long start = log.startPosition();
        long clamped = Math.max(start, Math.min(position, end));
        return clamped - (clamped - start) % PositionedLog.FRAME_LENGTH;
    }

    /** Rounds up to a frame boundary and clamps to the recorded range. */
    public static long alignUp(PositionedLog log, long position, long end) {
        long down = alignDown(log, position, end);
        return down < Math.min(position, end) ? down + PositionedLog.FRAME_LENGTH : down;
    }

    /**
     * The book after every message that ends at or before {@code position}.
     * Replays a window behind the position, doubling it until the window holds a
     * complete snapshot or reaches the start of the recording.
     */
    public static BookAt bookAt(PositionedLog log, long position, long initialWindow) {
        if (initialWindow < PositionedLog.FRAME_LENGTH) {
            throw new IllegalArgumentException("window is smaller than one frame");
        }
        long end = log.endPosition();
        long to = alignDown(log, position, end);
        for (long window = initialWindow; ; window *= 2) {
            long from = alignDown(log, to - window, end);
            BookBuilder builder = new BookBuilder();
            log.read(from, to, builder::onTick);
            if (builder.book() != null || from == log.startPosition()) {
                return new BookAt(to, builder.book(), from);
            }
        }
    }

    /**
     * Candles from the trades in whole frames within [from, to]. The first and
     * last candle can be partial when the range cuts through their interval.
     */
    public static CandleRange candles(PositionedLog log, long from, long to, long intervalNanos) {
        long end = log.endPosition();
        long alignedTo = alignDown(log, to, end);
        long alignedFrom = Math.min(alignUp(log, from, end), alignedTo);
        Candles candles = new Candles(intervalNanos);
        log.read(alignedFrom, alignedTo, candles::onTick);
        return new CandleRange(alignedFrom, alignedTo, candles.list());
    }

    private Rebuild() {
    }
}
