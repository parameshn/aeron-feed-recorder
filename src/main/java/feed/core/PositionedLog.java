package feed.core;

import java.util.function.Consumer;

/**
 * A recorded stream addressed by byte position. Every message occupies exactly
 * one frame of {@link #FRAME_LENGTH} bytes.
 */
public interface PositionedLog {
    /**
     * Aeron's 32 byte data header plus the 32 byte message. Term lengths are
     * powers of two of at least 64 KiB, so 64 byte frames never need padding
     * at the end of a term.
     */
    int FRAME_LENGTH = 64;

    long startPosition();

    /** Position just past the last recorded frame. Grows while recording. */
    long endPosition();

    /** Delivers, in order, the messages in frames within [from, to). Both must be frame boundaries. */
    void read(long from, long to, Consumer<Tick> consumer);
}
