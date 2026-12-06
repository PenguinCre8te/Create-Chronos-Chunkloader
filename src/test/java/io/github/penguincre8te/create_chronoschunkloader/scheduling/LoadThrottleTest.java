package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoadThrottleTest {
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
