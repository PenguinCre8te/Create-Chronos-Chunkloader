package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Tick-based scheduling of observed loaders. This does not wake unloaded chunks. */
public final class LoadedFairScheduler {
    private final ServiceFairSelector selector;
    private final int epochTicks;
    private final Map<UUID, ServiceFairSelector.Loader> observed = new HashMap<>();
    private final Set<UUID> serving = new HashSet<>();
    private Set<UUID> admitted = Set.of();
    private Set<UUID> pending;
    private int untilDecision;
    private int lastCapacity;

    public LoadedFairScheduler(double balanceLimit, int epochTicks) {
        if (epochTicks < 1) throw new IllegalArgumentException("invalid epoch");
        selector = new ServiceFairSelector(balanceLimit);
        this.epochTicks = epochTicks;
    }

    /** Called once per eligible loader each server tick; actual means full footprint is active. */
    public void observe(ServiceFairSelector.Loader loader, boolean actual) {
        if (observed.putIfAbsent(loader.id(), loader) != null) throw new IllegalArgumentException("duplicate loader observation");
        if (actual) serving.add(loader.owner());
    }

    public boolean admitted(UUID id) { return admitted.contains(id); }

    /** Called after all block entities tick. Handoffs have a one-tick release barrier. */
    public void endTick(boolean online, int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("negative capacity");
        if (!online) {
            admitted = Set.of();
            pending = null;
            untilDecision = 0;
            lastCapacity = 0;
            observed.clear();
            serving.clear();
            return;
        }
        Set<UUID> owners = new HashSet<>();
        observed.values().forEach(loader -> owners.add(loader.owner()));
        serving.retainAll(owners);
        selector.account(true, owners, serving);
        if (capacity == 0) {
            admitted = Set.of();
            pending = null;
            untilDecision = 0;
        } else if (pending != null) {
            Set<UUID> stillEligible = new HashSet<>(pending);
            stillEligible.retainAll(observed.keySet());
            admitted = Set.copyOf(stillEligible);
            pending = null;
        }
        Set<UUID> ownersWithAdmitted = new HashSet<>();
        observed.values().stream().filter(loader -> admitted.contains(loader.id())).forEach(loader -> ownersWithAdmitted.add(loader.owner()));
        boolean groupChanged = observed.values().stream().anyMatch(loader -> ownersWithAdmitted.contains(loader.owner()) && !admitted.contains(loader.id()));
        if (capacity > 0 && (--untilDecision <= 0 || capacity != lastCapacity || groupChanged || (admitted.isEmpty() && pending == null))) {
            List<ServiceFairSelector.Loader> choices = selector.selectGroups(new ArrayList<>(observed.values()), capacity);
            Set<UUID> next = new HashSet<>();
            choices.forEach(loader -> next.add(loader.id()));
            if (!next.equals(admitted)) {
                Set<UUID> retained = new HashSet<>(admitted);
                retained.retainAll(next);
                // If an owner's group changed, restart the whole observed group after the barrier.
                for (UUID owner : ownersWithAdmitted) {
                    boolean changed = observed.values().stream().anyMatch(loader -> loader.owner().equals(owner)
                            && admitted.contains(loader.id()) != next.contains(loader.id()));
                    if (changed) observed.values().stream().filter(loader -> loader.owner().equals(owner))
                            .forEach(loader -> retained.remove(loader.id()));
                }
                admitted = Set.copyOf(retained);
                pending = Set.copyOf(next);
            }
            untilDecision = epochTicks;
        }
        lastCapacity = capacity;
        observed.clear();
        serving.clear();
    }

    public ServiceFairSelector.Snapshot snapshot() { return selector.snapshot(); }
    public void restore(ServiceFairSelector.Snapshot snapshot) { selector.restore(snapshot); }
}
