package feed.core;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * One feed message with a fixed 32 byte little-endian layout.
 *
 * <pre>
 *  0  u8   type
 *  1  u8   side
 *  2  u16  reserved
 *  4  i32  sequence
 *  8  i64  event time, nanoseconds
 * 16  i64  price, in ticks
 * 24  i64  quantity
 * </pre>
 */
public record Tick(byte type, byte side, int seq, long timeNanos, long price, long qty) {
    public static final int LENGTH = 32;

    public static final byte SNAPSHOT_BEGIN = 1;
    public static final byte SNAPSHOT_LEVEL = 2;
    public static final byte SNAPSHOT_END = 3;
    /** Sets the total quantity at a price level. Zero removes the level. */
    public static final byte LEVEL = 4;
    /** A fill. Does not change the book; a LEVEL message follows it. */
    public static final byte TRADE = 5;

    public static final byte BID = 0;
    public static final byte ASK = 1;

    public static ByteBuffer newBuffer() {
        return ByteBuffer.allocateDirect(LENGTH).order(ByteOrder.LITTLE_ENDIAN);
    }

    public void encode(ByteBuffer b) {
        b.order(ByteOrder.LITTLE_ENDIAN);
        b.put(0, type).put(1, side).putShort(2, (short) 0).putInt(4, seq)
            .putLong(8, timeNanos).putLong(16, price).putLong(24, qty);
    }

    public static Tick decode(ByteBuffer b) {
        b.order(ByteOrder.LITTLE_ENDIAN);
        return new Tick(b.get(0), b.get(1), b.getInt(4), b.getLong(8), b.getLong(16), b.getLong(24));
    }
}
