package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Owner-first selection based on measured service; selection itself does not charge service. */
public final class ServiceFairSelector {
    public record Loader(UUID owner, UUID id, int rank) {
        public Loader {
            if (owner == null || id == null || rank < 1) throw new IllegalArgumentException("invalid loader");
        }
    }

    private final ServiceLedger ledger;
    private final Map<UUID, Map<UUID, Double>> credits = new HashMap<>();

    public ServiceFairSelector(double balanceLimit) {
        ledger = new ServiceLedger(balanceLimit);
    }

    /** Account only owners that actually delivered a full footprint this tick. */
    public void account(boolean online, Set<UUID> eligibleOwners, Set<UUID> activeOwners) {
        ledger.account(online, eligibleOwners, activeOwners);
        if (online) credits.keySet().retainAll(eligibleOwners);
    }

    /** Call at a controlled scheduling boundary, not once per render or tick. */
    public List<Loader> select(List<Loader> eligible, int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("negative capacity");
        Map<UUID, List<Loader>> owners = new HashMap<>();
        Set<UUID> ids = new HashSet<>();
        for (Loader loader : eligible) {
            if (!ids.add(loader.id())) throw new IllegalArgumentException("duplicate loader id");
            owners.computeIfAbsent(loader.owner(), ignored -> new ArrayList<>()).add(loader);
        }
        credits.keySet().retainAll(owners.keySet());
        for (var entry : owners.entrySet()) {
            Map<UUID, Double> ownerCredits = credits.get(entry.getKey());
            if (ownerCredits != null) {
                Set<UUID> eligibleIds = new HashSet<>();
                entry.getValue().forEach(loader -> eligibleIds.add(loader.id()));
                ownerCredits.keySet().retainAll(eligibleIds);
            }
        }
        List<UUID> ordered = owners.keySet().stream()
                .sorted(Comparator.<UUID>comparingDouble(ledger::balance).reversed().thenComparing(Comparator.naturalOrder()))
                .limit(capacity).toList();
        List<Loader> result = new ArrayList<>();
        for (UUID owner : ordered) result.add(selectLoader(owner, owners.get(owner)));
        return List.copyOf(result);
    }

    /** Select whole owner groups, counting each eligible loader against the budget. */
    public List<Loader> selectGroups(List<Loader> eligible, int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("negative capacity");
        Map<UUID, List<Loader>> groups = new HashMap<>();
        Set<UUID> ids = new HashSet<>();
        for (Loader loader : eligible) {
            if (!ids.add(loader.id())) throw new IllegalArgumentException("duplicate loader id");
            groups.computeIfAbsent(loader.owner(), ignored -> new ArrayList<>()).add(loader);
        }
        List<UUID> order = groups.keySet().stream()
                .sorted(Comparator.<UUID>comparingDouble(ledger::balance).reversed().thenComparing(Comparator.naturalOrder())).toList();
        List<Loader> result = new ArrayList<>();
        for (UUID owner : order) {
            List<Loader> group = groups.get(owner);
            if (group.size() > capacity - result.size()) continue;
            group.sort(Comparator.comparing(Loader::id));
            result.addAll(group);
        }
        return List.copyOf(result);
    }

    private Loader selectLoader(UUID owner, List<Loader> loaders) {
        loaders.sort(Comparator.comparing(Loader::id));
        Map<UUID, Double> ownerCredits = credits.computeIfAbsent(owner, ignored -> new HashMap<>());
        double total = 0, bestCredit = Double.NEGATIVE_INFINITY;
        Loader best = null;
        for (Loader loader : loaders) {
            double weight = 1.0 / loader.rank();
            total += weight;
            double credit = ownerCredits.merge(loader.id(), weight, Double::sum);
            if (credit > bestCredit) {
                best = loader;
                bestCredit = credit;
            }
        }
        ownerCredits.put(best.id(), bestCredit - total);
        return best;
    }

    public record Snapshot(Map<UUID, Double> balances, Map<UUID, Map<UUID, Double>> credits) {
        public Snapshot {
            balances = Map.copyOf(balances);
            Map<UUID, Map<UUID, Double>> copy = new HashMap<>();
            credits.forEach((owner, values) -> {
                if (owner == null) throw new IllegalArgumentException("null owner");
                values.forEach((id, credit) -> {
                    if (id == null || credit == null || !Double.isFinite(credit))
                        throw new IllegalArgumentException("invalid loader credit");
                });
                copy.put(owner, Map.copyOf(values));
            });
            credits = Map.copyOf(copy);
        }
    }

    public Snapshot snapshot() {
        return new Snapshot(ledger.snapshot(), credits);
    }

    public void restore(Snapshot snapshot) {
        ledger.restore(snapshot.balances());
        credits.clear();
        snapshot.credits().forEach((owner, values) -> credits.put(owner, new HashMap<>(values)));
    }
}
