package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServiceFairSelectorTest {
    private static UUID id(long id) { return new UUID(0, id); }
    private static final ServiceFairSelector.Loader A = new ServiceFairSelector.Loader(id(1), id(11), 1);
    private static final ServiceFairSelector.Loader B1 = new ServiceFairSelector.Loader(id(2), id(21), 1);
    private static final ServiceFairSelector.Loader B2 = new ServiceFairSelector.Loader(id(2), id(22), 2);

    @Test
    void groupSelectionPrioritizesOwnersOwedServiceAndNeverSplitsGroups() {
        var selector = new ServiceFairSelector(100);
        for (int i = 0; i < 10; i++) selector.account(true, Set.of(id(1), id(2)), Set.of(id(1)));
        assertEquals(List.of(B1, B2), selector.selectGroups(List.of(A, B1, B2), 2));
        assertEquals(List.of(A), selector.selectGroups(List.of(A, B1, B2), 1));
        assertEquals(3, selector.selectGroups(List.of(A, B1, B2), 3).size());
    }

    @Test
    void actualServiceIsEqualByOwnerAndWeightedWithinOwner() {
        var scheduler = new ServiceFairSelector(1000);
        int a = 0, b = 0, b1 = 0;
        for (int epoch = 0; epoch < 600; epoch++) {
            var selected = scheduler.select(List.of(A, B1, B2), 1).getFirst();
            if (selected.owner().equals(A.owner())) a++;
            else { b++; if (selected.equals(B1)) b1++; }
            for (int tick = 0; tick < 20; tick++)
                scheduler.account(true, Set.of(A.owner(), B1.owner()), Set.of(selected.owner()));
        }
        assertEquals(300, a);
        assertEquals(300, b);
        assertEquals(200, b1);
    }

    @Test
    void failedActivationDoesNotChargeOwner() {
        var scheduler = new ServiceFairSelector(100);
        assertEquals(A, scheduler.select(List.of(A, B1), 1).getFirst());
        for (int tick = 0; tick < 20; tick++)
            scheduler.account(true, Set.of(A.owner(), B1.owner()), Set.of());
        assertEquals(A, scheduler.select(List.of(A, B1), 1).getFirst());
    }

    @Test
    void boundedServiceDifferenceWithMultipleSlotsAndUnequalDurations() {
        var scheduler = new ServiceFairSelector(1000);
        var c = new ServiceFairSelector.Loader(id(3), id(31), 1);
        int[] served = new int[3];
        for (int epoch = 0; epoch < 600; epoch++) {
            var selected = scheduler.select(List.of(A, B1, B2, c), 2);
            assertEquals(2, selected.size());
            assertNotEquals(selected.get(0).owner(), selected.get(1).owner());
            int duration = epoch % 3 + 1;
            Set<UUID> active = Set.of(selected.get(0).owner(), selected.get(1).owner());
            for (UUID owner : active) served[(int) owner.getLeastSignificantBits() - 1] += duration;
            for (int tick = 0; tick < duration; tick++) scheduler.account(true, Set.of(id(1), id(2), id(3)), active);
        }
        assertTrue(java.util.Arrays.stream(served).max().orElseThrow() - java.util.Arrays.stream(served).min().orElseThrow() <= 4);
    }

    @Test
    void restoreContinuesSelectionAndOfflineFreezesAccounting() {
        var first = new ServiceFairSelector(100);
        for (int i = 0; i < 7; i++) {
            var chosen = first.select(List.of(A, B1, B2), 1).getFirst();
            first.account(true, Set.of(id(1), id(2)), Set.of(chosen.owner()));
        }
        var snap = first.snapshot();
        first.account(false, Set.of(), Set.of());
        assertEquals(snap, first.snapshot());
        var second = new ServiceFairSelector(100);
        second.restore(snap);
        for (int i = 0; i < 40; i++) {
            var selected = first.select(List.of(A, B1, B2), 1);
            assertEquals(selected, second.select(List.of(A, B1, B2), 1));
            var active = Set.of(selected.getFirst().owner());
            first.account(true, Set.of(id(1), id(2)), active);
            second.account(true, Set.of(id(1), id(2)), active);
        }
    }
}
