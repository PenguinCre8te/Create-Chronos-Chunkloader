package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoadThrottleTest {
    @Test
    void commandLimitedTickRateTriggersEmergency() {
        var controller = new LoadThrottle(2);
        double normal = LoadThrottle.effectiveMspt(5, 20);
        assertEquals(50, normal);
        controller.sample(true, normal, 0.5, 10);
        assertEquals(1, controller.sample(true, normal, 0.5, 10));
        assertEquals(1, controller.sample(true, LoadThrottle.effectiveMspt(5, 15), 0.5, 10));
        assertFalse(controller.emergency());
        assertEquals(0, controller.sample(true, LoadThrottle.effectiveMspt(5, 10), 0.5, 10));
        assertTrue(controller.emergency());
        assertEquals(0, controller.sample(true, normal, 0.5, 10));
        assertFalse(controller.emergency());
        assertEquals(1, controller.sample(true, normal, 0.5, 10));
        assertEquals(80, LoadThrottle.effectiveMspt(80, 20));
        assertThrows(IllegalArgumentException.class, () -> LoadThrottle.effectiveMspt(5, 0));
    }
    @Test
    void slowRecoveryAndImmediateEmergencyShutdown() {
        var controller = new LoadThrottle(3);
        assertEquals(0, controller.sample(true, 40, 0.70, 5));
        assertEquals(0, controller.sample(true, 40, 0.70, 5));
        assertEquals(1, controller.sample(true, 40, 0.70, 5));
        for (int i = 0; i < 6; i++) controller.sample(true, 40, 0.70, 5);
        assertEquals(0, controller.sample(true, 1000.0 / 14, 0.70, 5));
        assertTrue(controller.emergency());
        assertEquals(0, controller.sample(true, 40, 0.70, 5));
        assertFalse(controller.emergency());
        assertEquals(0, controller.sample(true, 40, 0.91, 5));
        assertTrue(controller.emergency());
        assertEquals(0, controller.sample(false, 40, 0.70, 5));
    }

    @Test
    void graduallyReducesWhenTargetsAreMissed() {
        var controller = new LoadThrottle(2);
        for (int i = 0; i < 6; i++) controller.sample(true, 40, 0.70, 5);
        assertEquals(3, controller.sample(true, 55, 0.70, 5));
        assertEquals(2, controller.sample(true, 55, 0.70, 5));
        assertEquals(2, controller.sample(true, 40, 0.81, 5));
        assertEquals(1, controller.sample(true, 40, 0.81, 5));
        assertEquals(1, controller.sample(true, 40, 0.79, 1));
    }
}
