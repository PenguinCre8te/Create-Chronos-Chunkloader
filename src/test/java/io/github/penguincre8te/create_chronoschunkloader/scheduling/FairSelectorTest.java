package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FairSelectorTest {
    private static UUID id(long n) { return new UUID(0, n); }

    @Test
    void equalOwnerServiceDespiteDifferentAnchorCounts() {
        FairSelector scheduler = new FairSelector();
        var a = new FairSelector.Anchor(id(1), id(10), 1);
        var b1 = new FairSelector.Anchor(id(2), id(20), 1);
        var b2 = new FairSelector.Anchor(id(2), id(21), 2);
        int aCount = 0, bCount = 0, firstRank = 0;
        for (int i = 0; i < 600; i++) {
            var chosen = scheduler.select(List.of(a, b1, b2), 1).getFirst();
            if (chosen.owner().equals(id(1))) aCount++;
            else {
                bCount++;
                if (chosen.id().equals(b1.id())) firstRank++;
            }
        }
        assertEquals(300, aCount);
        assertEquals(300, bCount);
        assertEquals(200, firstRank);
    }

    @Test
    void capacityNeverSelectsAnOwnerTwice() {
        FairSelector scheduler = new FairSelector();
        var a = new FairSelector.Anchor(id(1), id(10), 1);
        var b = new FairSelector.Anchor(id(1), id(11), 2);
        assertEquals(1, scheduler.select(List.of(a, b), 10).size());
        assertTrue(scheduler.select(List.of(a, b), 0).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> scheduler.select(List.of(a, a), 1));
    }

    @Test
    void rotatesOwnersWithMultipleSlots() {
        FairSelector scheduler = new FairSelector();
        var anchors = List.of(new FairSelector.Anchor(id(1), id(10), 1),
                new FairSelector.Anchor(id(2), id(20), 1),
                new FairSelector.Anchor(id(3), id(30), 1));
        int[] counts = new int[3];
        for (int i = 0; i < 300; i++)
            for (var anchor : scheduler.select(anchors, 2)) counts[(int) anchor.owner().getLeastSignificantBits() - 1]++;
        assertArrayEquals(new int[]{200, 200, 200}, counts);
    }

    @Test
    void snapshotRestoresSelectionAndIsIndependentOfLaterMutations() {
        var anchors = List.of(new FairSelector.Anchor(id(1), id(10), 1),
                new FairSelector.Anchor(id(1), id(11), 2),
                new FairSelector.Anchor(id(2), id(20), 1));
        FairSelector original = new FairSelector();
        for (int i = 0; i < 5; i++) original.select(anchors, 1);
        var snapshot = original.snapshot();
        FairSelector restored = new FairSelector();
        restored.restore(snapshot);
        for (int i = 0; i < 100; i++)
            assertEquals(original.select(anchors, 1), restored.select(anchors, 1));
        FairSelector restoredAgain = new FairSelector();
        restoredAgain.restore(snapshot);
        FairSelector freshCopy = new FairSelector();
        freshCopy.restore(snapshot);
        assertEquals(freshCopy.select(anchors, 1), restoredAgain.select(anchors, 1));
    }
}
