package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.Collection;
import java.util.Comparator;

/** Round-robin cursor which tolerates entries being added or removed between turns. */
public final class WakeRotation<K> {
    private final Comparator<K> order;
    private K last;

    public WakeRotation(Comparator<K> order) { this.order = order; }

    public K next(Collection<K> entries) {
        K next = entries.stream().filter(key -> last == null || order.compare(key, last) > 0).min(order).orElse(null);
        if (next == null) next = entries.stream().min(order).orElse(null);
        if (next != null) last = next;
        return next;
    }
}
