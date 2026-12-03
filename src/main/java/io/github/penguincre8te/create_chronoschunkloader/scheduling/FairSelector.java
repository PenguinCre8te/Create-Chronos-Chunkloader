package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Epoch-level selection prototype. The caller must supply only eligible anchors and
 * execute equal-length service epochs; this class does not manage tickets or locks.
 */
public final class FairSelector {
    public record Anchor(UUID owner, UUID id, int rank) {
        public Anchor {
            if (owner == null || id == null || rank < 1) throw new IllegalArgumentException("invalid anchor");
        }
    }

    private UUID lastOwner;
    private final Map<UUID, Map<UUID, Double>> deficits = new HashMap<>();

    /** A snapshot is a value copy; serializing it is the integration layer's responsibility. */
    public record Snapshot(UUID lastOwner, Map<UUID, Map<UUID, Double>> deficits) {
        public Snapshot {
            Map<UUID, Map<UUID, Double>> copy = new HashMap<>();
            deficits.forEach((owner, entries) -> {
                if (owner == null || entries == null) throw new IllegalArgumentException("invalid owner state");
                Map<UUID, Double> values = new HashMap<>();
                entries.forEach((id, credit) -> {
                    if (id == null || credit == null || !Double.isFinite(credit))
                        throw new IllegalArgumentException("invalid deficit");
                    values.put(id, credit);
                });
                copy.put(owner, Map.copyOf(values));
            });
            deficits = Map.copyOf(copy);
        }
    }

    public Snapshot snapshot() {
        return new Snapshot(lastOwner, deficits);
    }

    public void restore(Snapshot snapshot) {
        if (snapshot == null) throw new IllegalArgumentException("null snapshot");
        deficits.clear();
        snapshot.deficits().forEach((owner, credit) -> deficits.put(owner, new HashMap<>(credit)));
        lastOwner = snapshot.lastOwner();
    }

    /**
     * At most one anchor per owner is selected. Extra capacity is left unused so
     * an owner's anchor count cannot increase its aggregate service entitlement.
     */
    public List<Anchor> select(List<Anchor> eligible, int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("negative capacity");
        Map<UUID, List<Anchor>> owners = new LinkedHashMap<>();
        Set<UUID> seen = new HashSet<>();
        for (Anchor anchor : eligible) {
            if (!seen.add(anchor.id())) throw new IllegalArgumentException("duplicate anchor id");
            owners.computeIfAbsent(anchor.owner(), ignored -> new ArrayList<>()).add(anchor);
        }
        // Idle owners and their anchors do not accumulate a future windfall.
        deficits.keySet().retainAll(owners.keySet());
        if (capacity == 0 || owners.isEmpty()) return List.of();

        List<UUID> order = owners.keySet().stream().sorted().toList();
        int start = 0;
        if (lastOwner != null) {
            while (start < order.size() && order.get(start).compareTo(lastOwner) <= 0) start++;
            if (start == order.size()) start = 0;
        }
        List<Anchor> selected = new ArrayList<>();
        for (int i = 0; i < Math.min(capacity, order.size()); i++) {
            UUID owner = order.get((start + i) % order.size());
            selected.add(selectWithinOwner(owner, owners.get(owner)));
            lastOwner = owner;
        }
        return List.copyOf(selected);
    }

    private Anchor selectWithinOwner(UUID owner, List<Anchor> anchors) {
        anchors.sort(Comparator.comparing(Anchor::id));
        Map<UUID, Double> credit = deficits.computeIfAbsent(owner, ignored -> new HashMap<>());
        Set<UUID> eligibleIds = new HashSet<>();
        for (Anchor anchor : anchors) eligibleIds.add(anchor.id());
        credit.keySet().retainAll(eligibleIds);
        double totalWeight = 0;
        Anchor best = null;
        double bestCredit = Double.NEGATIVE_INFINITY;
        for (Anchor anchor : anchors) {
            double weight = 1.0 / anchor.rank();
            totalWeight += weight;
            double current = credit.merge(anchor.id(), weight, Double::sum);
            if (current > bestCredit) {
                best = anchor;
                bestCredit = current;
            }
        }
        credit.put(best.id(), bestCredit - totalWeight);
        return best;
    }
}
