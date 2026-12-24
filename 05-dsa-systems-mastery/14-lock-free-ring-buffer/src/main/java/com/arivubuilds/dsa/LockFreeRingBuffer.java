package com.arivubuilds.dsa;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lock-free power-of-two ring buffer using bitwise masking ({@code sequence & mask}), padded
 * sequence holders to mitigate cache-line false sharing, and a sequence barrier exposing the
 * highest contiguous published sequence to consumers.
 */
public final class LockFreeRingBuffer<E> {

    private final int capacity;
    private final long mask;
    private final Object[] entries;

    private final PaddedSequence claimedSequence = new PaddedSequence(-1L);
    private final PaddedSequence publishedSequence = new PaddedSequence(-1L);
    private final PaddedSequence consumedSequence = new PaddedSequence(-1L);

    /**
     * Cache-line padding fields around an {@link AtomicLong} sequence cursor to reduce false sharing
     * between adjacent sequence variables on 64-byte CPU cache lines.
     */
    private static final class PaddedSequence {
        @SuppressWarnings("unused")
        private long p1, p2, p3, p4, p5, p6, p7;
        private final AtomicLong value;
        @SuppressWarnings("unused")
        private long p8, p9, p10, p11, p12, p13, p14;

        PaddedSequence(long initialValue) {
            this.value = new AtomicLong(initialValue);
        }

        long getOpaque() {
            return value.getOpaque();
        }

        long getAcquire() {
            return value.getAcquire();
        }

        void setRelease(long nextValue) {
            value.setRelease(nextValue);
        }

        boolean compareAndSet(long expected, long update) {
            return value.compareAndSet(expected, update);
        }
    }

    /**
     * Barrier exposing the contiguous published sequence available for consumer reads.
     */
    public interface SequenceBarrier {
        long cursor();
    }

    public LockFreeRingBuffer(int capacity) {
        if (capacity <= 0 || (capacity & (capacity - 1)) != 0) {
            throw new IllegalArgumentException(
                    "capacity must be a positive power of two, got: " + capacity
            );
        }
        this.capacity = capacity;
        this.mask = capacity - 1L;
        this.entries = new Object[capacity];
    }

    public SequenceBarrier newBarrier() {
        return publishedSequence::getAcquire;
    }

    /**
     * Attempts to claim a sequence slot, write {@code item}, and advance the published barrier
     * without blocking. Returns {@code false} if the ring has no free capacity relative to the
     * consumer cursor.
     */
    public boolean tryPublish(E item) {
        Objects.requireNonNull(item, "item must not be null");

        while (true) {
            long currentClaimed = claimedSequence.getOpaque();
            long nextSeq = currentClaimed + 1L;
            long wrapPoint = nextSeq - capacity;
            long minConsumed = consumedSequence.getAcquire();

            if (wrapPoint > minConsumed) {
                return false;
            }

            if (claimedSequence.compareAndSet(currentClaimed, nextSeq)) {
                int slot = (int) (nextSeq & mask);
                entries[slot] = item;
                while (publishedSequence.getOpaque() != currentClaimed) {
                    Thread.onSpinWait();
                }
                publishedSequence.setRelease(nextSeq);
                return true;
            }
        }
    }

    /**
     * Attempts to read the next published item without blocking.
     */
    @SuppressWarnings("unchecked")
    public Optional<E> tryPoll() {
        long currentConsumed = consumedSequence.getOpaque();
        long nextSeq = currentConsumed + 1L;
        long availablePublished = publishedSequence.getAcquire();

        if (nextSeq > availablePublished) {
            return Optional.empty();
        }

        int slot = (int) (nextSeq & mask);
        E item = (E) entries[slot];
        entries[slot] = null;
        consumedSequence.setRelease(nextSeq);
        return Optional.ofNullable(item);
    }

    public int capacity() {
        return capacity;
    }

    public long publishedCursor() {
        return publishedSequence.getAcquire();
    }

    public long consumedCursor() {
        return consumedSequence.getAcquire();
    }

    public long approximateSize() {
        long pub = publishedSequence.getAcquire();
        long cons = consumedSequence.getAcquire();
        return Math.max(0L, pub - cons);
    }
}