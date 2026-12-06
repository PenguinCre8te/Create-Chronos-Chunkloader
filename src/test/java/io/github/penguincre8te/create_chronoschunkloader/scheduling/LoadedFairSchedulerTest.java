package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoadedFairSchedulerTest {
    private static UUID id(long id) { return new UUID(0, id); }

    @Test
    void newlyObservedSiblingTriggersWholeGroupHandoff() {
        var scheduler = new LoadedFairScheduler(10000, 200);
        var a = new ServiceFairSelector.Loader(id(1), id(11), 1);
        var sibling = new ServiceFairSelector.Loader(id(1), id(12), 1);
        for (int tick = 0; tick < 3; tick++) {
            scheduler.observe(a, scheduler.admitted(a.id()));
            scheduler.endTick(true, 2);
        }
        assertTrue(scheduler.admitted(a.id()));
        scheduler.observe(a, true);
        scheduler.observe(sibling, false);
        scheduler.endTick(true, 2);
        assertFalse(scheduler.admitted(a.id()));
        assertFalse(scheduler.admitted(sibling.id()));
        scheduler.observe(a, false);
        scheduler.observe(sibling, false);
        scheduler.endTick(true, 2);
        assertTrue(scheduler.admitted(a.id()));
        assertTrue(scheduler.admitted(sibling.id()));
    }

    @Test
    void entireObservedOwnerGroupFitsOrWaitsAndEmergencyClearsImmediately() {
        var scheduler = new LoadedFairScheduler(10000, 20);
        var a = new ServiceFairSelector.Loader(id(1), id(11), 1);
        var a2 = new ServiceFairSelector.Loader(id(1), id(12), 1);
        for (int tick = 0; tick < 30; tick++) {
            scheduler.observe(a, scheduler.admitted(a.id()));
            scheduler.observe(a2, scheduler.admitted(a2.id()));
            scheduler.endTick(true, 1);
            assertFalse(scheduler.admitted(a.id()));
            assertFalse(scheduler.admitted(a2.id()));
        }
        for (int tick = 0; tick < 3; tick++) {
            scheduler.observe(a, scheduler.admitted(a.id()));
            scheduler.observe(a2, scheduler.admitted(a2.id()));
            scheduler.endTick(true, 2);
        }
        assertTrue(scheduler.admitted(a.id()));
        assertTrue(scheduler.admitted(a2.id()));
        scheduler.observe(a, true);
        scheduler.observe(a2, true);
        scheduler.endTick(true, 0);
        assertFalse(scheduler.admitted(a.id()));
        assertFalse(scheduler.admitted(a2.id()));
    }
    @Test
    void loadedOwnersShareActualTimeAndHandoffsReleaseFirst() {
        var scheduler = new LoadedFairScheduler(10000, 20);
        var a = new ServiceFairSelector.Loader(id(1), id(11), 1);
        var b = new ServiceFairSelector.Loader(id(2), id(12), 1);
        int aTicks = 0, bTicks = 0;
        boolean sawBarrier = false;
        for (int tick = 0; tick < 2000; tick++) {
            boolean activeA = scheduler.admitted(a.id()), activeB = scheduler.admitted(b.id());
            assertFalse(activeA && activeB);
            if (activeA) aTicks++;
            if (activeB) bTicks++;
            if (tick > 30 && !activeA && !activeB) sawBarrier = true;
            for (var loader : List.of(a, b)) scheduler.observe(loader, scheduler.admitted(loader.id()));
            scheduler.endTick(true, 1);
        }
        assertTrue(sawBarrier);
        assertTrue(Math.abs(aTicks - bTicks) <= 20, aTicks + " vs " + bTicks);
        scheduler.endTick(false, 1);
        assertFalse(scheduler.admitted(a.id()));
        assertFalse(scheduler.admitted(b.id()));
    }

    @Test
    void unloadedCandidateCanBeAdmittedWhenProbedAgain() {
        var scheduler = new LoadedFairScheduler(10000, 200);
        var a = new ServiceFairSelector.Loader(id(1), id(11), 1);
        var b = new ServiceFairSelector.Loader(id(2), id(12), 1);
        boolean bWasAdmitted = false;
        for (int tick = 0; tick < 1200; tick++) {
            boolean probeB = tick >= 300 && tick < 600;
            boolean activeA = scheduler.admitted(a.id());
            boolean activeB = scheduler.admitted(b.id());
            if (activeB) bWasAdmitted = true;
            if (activeA || !probeB) scheduler.observe(a, activeA);
            if (probeB || activeB) scheduler.observe(b, activeB);
            scheduler.endTick(true, 1);
        }
        assertTrue(bWasAdmitted);
    }
}
