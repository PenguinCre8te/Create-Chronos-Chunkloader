package io.github.penguincre8te.create_chronoschunkloader.anchor;

import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnchorTierTest {
    @Test
    void speedThresholdsAreSymmetricAndClampAtMaximum() {
        assertEquals(0, AnchorTier.ANDESITE.width(0));
        assertEquals(1, AnchorTier.ANDESITE.width(63));
        assertEquals(2, AnchorTier.ANDESITE.width(-64));
        assertEquals(2, AnchorTier.ANDESITE.width(300));
        assertEquals(1, AnchorTier.BRASS.width(31));
        assertEquals(2, AnchorTier.BRASS.width(32));
        assertEquals(3, AnchorTier.BRASS.width(64));
        assertEquals(4, AnchorTier.BRASS.width(128));
        assertEquals(5, AnchorTier.BRASS.width(-256));
        assertThrows(IllegalArgumentException.class, () -> AnchorTier.BRASS.width(Float.NaN));
    }

    @Test
    void evenFootprintsFavorPositiveAxesAndNegativeCoordinatesFloorCorrectly() {
        assertEquals(Set.of(new AnchorTier.Chunk(-1, -1), new AnchorTier.Chunk(0, -1),
                new AnchorTier.Chunk(-1, 0), new AnchorTier.Chunk(0, 0)),
                Set.copyOf(AnchorTier.ANDESITE.footprint(-1, -1, 64)));
        assertEquals(25, AnchorTier.BRASS.footprint(0, 0, 256).size());
        assertTrue(AnchorTier.BRASS.footprint(0, 0, 0).isEmpty());
    }
}
