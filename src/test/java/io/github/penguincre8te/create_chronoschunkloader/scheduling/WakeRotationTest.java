package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WakeRotationTest {
    @Test
    void rotatesAndSurvivesChangesInRegistry() {
        var rotation = new WakeRotation<Integer>(Comparator.naturalOrder());
        assertNull(rotation.next(List.of()));
        assertEquals(1, rotation.next(List.of(3, 1, 2)));
        assertEquals(2, rotation.next(List.of(3, 1, 2)));
        assertEquals(3, rotation.next(List.of(3, 1)));
        assertEquals(4, rotation.next(List.of(1, 4)));
        assertEquals(1, rotation.next(List.of(1, 4)));
        assertEquals(4, rotation.next(List.of(1, 4)));
    }
}
