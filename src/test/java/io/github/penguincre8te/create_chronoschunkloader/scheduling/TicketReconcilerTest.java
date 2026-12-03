package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TicketReconcilerTest {
    @Test
    void addsBeforeRemovingAndOnlyReportsReadyWhenComplete() {
        TicketReconciler<Integer, Integer> queue = new TicketReconciler<Integer, Integer>(Comparator.naturalOrder(), Comparator.naturalOrder());
        queue.restoreActual(1, Set.of(1, 2));
        queue.setTarget(1, Set.of(2, 3));
        List<String> changes = new ArrayList<>();
        assertEquals(1, queue.process(1, (owner, chunk, add) -> { changes.add((add ? "+" : "-") + chunk); return true; }));
        assertFalse(queue.isReady(1));
        queue.process(1, (owner, chunk, add) -> { changes.add((add ? "+" : "-") + chunk); return true; });
        assertEquals(List.of("+3", "-1"), changes);
        assertTrue(queue.isReady(1));
        queue.setTarget(1, Set.of());
        assertFalse(queue.isReady(1));
        assertEquals(2, queue.process(10, (owner, chunk, add) -> true));
    }

    @Test
    void failedOperationsCountAgainstBudgetAndCannotStarveOthers() {
        TicketReconciler<Integer, Integer> queue = new TicketReconciler<Integer, Integer>(Comparator.naturalOrder(), Comparator.naturalOrder());
        queue.setTarget(1, Set.of(1));
        queue.setTarget(2, Set.of(2));
        List<Integer> attempted = new ArrayList<>();
        assertEquals(3, queue.process(3, (owner, chunk, add) -> { attempted.add(owner); return owner != 1; }));
        assertEquals(List.of(1, 2, 1), attempted);
        assertFalse(queue.isReady(1));
        assertTrue(queue.isReady(2));
    }

    @Test
    void targetChangesBeforeProcessingDoNotApplyObsoleteTickets() {
        TicketReconciler<Integer, Integer> queue = new TicketReconciler<Integer, Integer>(Comparator.naturalOrder(), Comparator.naturalOrder());
        queue.setTarget(1, Set.of(1));
        queue.setTarget(1, Set.of(2));
        List<Integer> changes = new ArrayList<>();
        queue.process(3, (owner, chunk, add) -> { changes.add(chunk); return true; });
        assertEquals(List.of(2), changes);
    }
}
