package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyControllerTest {
    @Test
    void hysteresisCooldownAndOfflineFreeze() {
        var controller = new ConcurrencyController(1, 5, 0.1, 1);
        assertEquals(5, controller.sample(true, 0.14));
        assertEquals(4, controller.sample(true, 0.16));
        assertEquals(0, controller.sample(false, 1));
        assertEquals(4, controller.sample(true, 1));
        assertEquals(3, controller.sample(true, 1));
        assertEquals(3, controller.sample(true, 0));
        assertEquals(4, controller.sample(true, 0));
        assertThrows(IllegalArgumentException.class, () -> controller.sample(true, Double.NaN));
    }
}
