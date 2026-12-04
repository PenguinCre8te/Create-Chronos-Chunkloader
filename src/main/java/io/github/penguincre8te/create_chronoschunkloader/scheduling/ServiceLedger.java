package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Tracks actual owner service, rather than assuming every selection succeeded. */
public final class ServiceLedger {
    private final double limit;
    private final Map<UUID, Double> balances = new HashMap<>();

    public ServiceLedger(double limit) {
        if (!Double.isFinite(limit) || limit <= 0) throw new IllegalArgumentException("invalid balance limit");
        this.limit = limit;
    }

    /**
     * Account for one tick. Only eligible owners participate; activeOwners must
     * contain owners whose complete footprint actually delivered service. The
     * caller is responsible for ensuring at most one active loader per owner.
     * Offline ticks freeze the ledger entirely.
     */
    public void account(boolean online, Set<UUID> eligibleOwners, Set<UUID> activeOwners) {
        if (!online) return;
        if (eligibleOwners.stream().anyMatch(java.util.Objects::isNull)
                || activeOwners.stream().anyMatch(java.util.Objects::isNull) || !eligibleOwners.containsAll(activeOwners))
            throw new IllegalArgumentException("active owners must be eligible");
        balances.keySet().retainAll(eligibleOwners);
        if (eligibleOwners.isEmpty()) return;
        double entitlement = (double) activeOwners.size() / eligibleOwners.size();
        for (UUID owner : eligibleOwners) {
            double change = entitlement - (activeOwners.contains(owner) ? 1 : 0);
            balances.compute(owner, (ignored, old) -> Math.max(-limit, Math.min(limit, (old == null ? 0 : old) + change)));
        }
    }

    /** Higher balance means the owner is owed more service. */
    public double balance(UUID owner) {
        if (owner == null) throw new IllegalArgumentException("null owner");
        return balances.getOrDefault(owner, 0.0);
    }

    public Map<UUID, Double> snapshot() {
        return Map.copyOf(balances);
    }

    public void restore(Map<UUID, Double> snapshot) {
        Map<UUID, Double> copy = new HashMap<>();
        snapshot.forEach((owner, value) -> {
            if (owner == null || value == null || !Double.isFinite(value) || Math.abs(value) > limit)
                throw new IllegalArgumentException("invalid balance snapshot");
            copy.put(owner, value);
        });
        balances.clear();
        balances.putAll(copy);
    }
}
