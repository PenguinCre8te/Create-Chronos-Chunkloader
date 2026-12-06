package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoadThrottleTest {
    @Test
    void growsAndShrinksOneStepAfterSustainedLoad() {
        var controller = new LoadThrottle(3);
        assertEquals(0, controller.sample(true, 30, 5));
        assertEquals(0, controller.sample(true, 30, 5));
        assertEquals(1, controller.sample(true, 30, 5));
        for (int i = 0; i < 6; i++) controller.sample(true, 30, 5);
        assertEquals(3, controller.sample(true, 100, 5));
        assertTrue(controller.overTarget());
        assertEquals(3, controller.sample(true, 100, 5));
        assertEquals(2, controller.sample(true, 100, 5));
        assertEquals(2, controller.sample(true, 35, 5));
        assertEquals(2, controller.sample(true, 40, 5));
        assertFalse(controller.overTarget());
        assertEquals(2, controller.sample(true, 37, 5));
    }

    @Test
    void bandAndDirectionChangesResetCountersAndOfflineFreezesLoaders() {
        var controller = new LoadThrottle(2);
        controller.sample(true, 34, 5);
        controller.sample(true, 37, 5);
        assertEquals(0, controller.sample(true, 34, 5));
        assertEquals(1, controller.sample(true, 34, 5));
        assertEquals(1, controller.sample(true, 41, 5));
        assertEquals(1, controller.sample(true, 34, 5));
        assertEquals(1, controller.sample(true, 41, 5));
        assertEquals(0, controller.sample(false, 10, 5));
        assertEquals(0, controller.sample(true, 34, 5));
        assertThrows(IllegalArgumentException.class, () -> controller.sample(true, Double.NaN, 5));
    }
}
