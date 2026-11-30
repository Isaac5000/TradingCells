package com.cosmocraft.trading_cells.feature.logistics.domain.model;

import java.util.Comparator;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * Server-thread-owned extraction queue ordered by due tick, then insertion order.
 * It neither accesses the world nor decides the amount or frequency of transfers.
 *
 * @param <K> immutable extraction identity supplied by the caller
 */
public final class ExtractionSchedule<K> {
    private final PriorityQueue<Entry<K>> entries = new PriorityQueue<>(
            Comparator.<Entry<K>>comparingLong(Entry::dueTick).thenComparingLong(Entry::sequence));
    private long nextSequence;

    public int size() {
        return entries.size();
    }

    /** Schedules an extraction for an absolute world tick. */
    public void schedule(K key, long dueTick) {
        entries.add(new Entry<>(Objects.requireNonNull(key), dueTick, nextSequence++));
    }

    /** Removes all pending extractions belonging to the selected identities. */
    public void removeMatching(Predicate<? super K> predicate) {
        entries.removeIf(entry -> predicate.test(entry.key()));
    }

    /** Removes the first due identity, or returns null if no entry is due yet. */
    public K pollDue(long nowTick) {
        Entry<K> next = entries.peek();
        if (next == null || next.dueTick() > nowTick) {
            return null;
        }
        return entries.remove().key();
    }

    private record Entry<K>(K key, long dueTick, long sequence) {
    }
}
