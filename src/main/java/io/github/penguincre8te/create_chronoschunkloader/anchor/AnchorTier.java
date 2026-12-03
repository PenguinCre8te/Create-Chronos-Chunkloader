package io.github.penguincre8te.create_chronoschunkloader.anchor;

import java.util.ArrayList;
import java.util.List;

/** Footprint calculation only; this does not acquire chunk tickets. */
public enum AnchorTier {
    ANDESITE, BRASS;

    public record Chunk(int x, int z) { }

    public int width(float speed) {
        if (!Float.isFinite(speed)) throw new IllegalArgumentException("invalid speed");
        float rpm = Math.abs(speed);
        if (rpm == 0) return 0;
        if (this == ANDESITE) return rpm >= 64 ? 2 : 1;
        if (rpm >= 256) return 5;
        if (rpm >= 128) return 4;
        if (rpm >= 64) return 3;
        if (rpm >= 32) return 2;
        return 1;
    }

    public List<Chunk> footprint(int blockX, int blockZ, float speed) {
        int width = width(speed);
        if (width == 0) return List.of();
        int baseX = Math.floorDiv(blockX, 16) - (width - 1) / 2;
        int baseZ = Math.floorDiv(blockZ, 16) - (width - 1) / 2;
        List<Chunk> result = new ArrayList<>(width * width);
        for (int x = 0; x < width; x++)
            for (int z = 0; z < width; z++) result.add(new Chunk(baseX + x, baseZ + z));
        return List.copyOf(result);
    }
}
