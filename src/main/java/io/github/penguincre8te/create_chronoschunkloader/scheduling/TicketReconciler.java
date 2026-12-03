package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Budgeted ticket-diff prototype. Callers must reconcile persisted tickets before
 * relying on this state; no Minecraft tickets are acquired by this class itself.
 */
public final class TicketReconciler<K, C> {
    @FunctionalInterface
    public interface TicketOperation<K, C> {
        /** True only if the backend is known to be in the requested state afterwards. */
        boolean apply(K owner, C chunk, boolean add);
    }

    private final Comparator<K> ownerOrder;
    private final Comparator<C> chunkOrder;
    private final Map<K, Set<C>> actual = new HashMap<>();
    private final Map<K, Set<C>> target = new HashMap<>();
    private K lastOwner;

    public TicketReconciler(Comparator<K> ownerOrder, Comparator<C> chunkOrder) {
        this.ownerOrder = ownerOrder;
        this.chunkOrder = chunkOrder;
    }

    public void setTarget(K owner, Set<C> chunks) {
        if (owner == null) throw new IllegalArgumentException("null owner");
        target.put(owner, Set.copyOf(chunks));
    }

    /** Use only after independently verifying the backend's existing tickets. */
    public void restoreActual(K owner, Set<C> chunks) {
        if (owner == null) throw new IllegalArgumentException("null owner");
        actual.put(owner, new HashSet<>(Set.copyOf(chunks)));
    }

    public boolean isReady(K owner) {
        Set<C> desired = target.getOrDefault(owner, Set.of());
        return !desired.isEmpty() && desired.equals(actual.getOrDefault(owner, Set.of()));
    }

    /** Attempts at most {@code budget} operations, including failed attempts. */
    public int process(int budget, TicketOperation<K, C> operation) {
        if (budget < 0) throw new IllegalArgumentException("negative budget");
        int attempts = 0;
        while (attempts < budget) {
            List<K> pending = pendingOwners();
            if (pending.isEmpty()) break;
            int next = 0;
            if (lastOwner != null) {
                while (next < pending.size() && ownerOrder.compare(pending.get(next), lastOwner) <= 0) next++;
                if (next == pending.size()) next = 0;
            }
            K owner = pending.get(next);
            Set<C> desired = target.getOrDefault(owner, Set.of());
            Set<C> current = actual.computeIfAbsent(owner, ignored -> new HashSet<>());
            C chunk = desired.stream().filter(c -> !current.contains(c)).min(chunkOrder).orElse(null);
            boolean add = chunk != null;
            if (!add) chunk = current.stream().filter(c -> !desired.contains(c)).min(chunkOrder).orElseThrow();
            if (operation.apply(owner, chunk, add)) {
                if (add) current.add(chunk);
                else current.remove(chunk);
            }
            attempts++;
            lastOwner = owner;
        }
        return attempts;
    }

    private List<K> pendingOwners() {
        Set<K> owners = new HashSet<>(actual.keySet());
        owners.addAll(target.keySet());
        List<K> pending = new ArrayList<>();
        for (K owner : owners)
            if (!actual.getOrDefault(owner, Set.of()).equals(target.getOrDefault(owner, Set.of()))) pending.add(owner);
        pending.sort(ownerOrder);
        return pending;
    }
}
