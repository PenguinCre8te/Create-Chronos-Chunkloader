package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PressureIndexTest {
    @Test
    void smoothsAndIgnoresOfflineSamples() {
        PressureIndex pressure = new PressureIndex(0.5);
        assertEquals(0, pressure.sample(true, 35, 65, 100));
        assertEquals(0.5, pressure.sample(true, 60, 65, 100));
        assertEquals(0.5, pressure.sample(false, 100, 100, 100));
        assertEquals(0.75, pressure.sample(true, 35, 90, 100));
        assertEquals(0.375, pressure.sample(true, 0, 0, 100));
        assertThrows(IllegalArgumentException.class, () -> pressure.sample(true, Double.NaN, 1, 100));
    }
}
