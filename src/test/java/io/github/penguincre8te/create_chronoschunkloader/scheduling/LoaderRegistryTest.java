package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoaderRegistryTest {
    @Test
    void registrySurvivesSaveAndRemovalAcrossDimensions() {
        LoaderRegistry registry = new LoaderRegistry();
        var overworld = new LoaderRegistry.Key(ResourceLocation.parse("minecraft:overworld"), new BlockPos(-100, 64, 300));
        var nether = new LoaderRegistry.Key(ResourceLocation.parse("minecraft:the_nether"), new BlockPos(-100, 64, 300));
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        registry.register(overworld, first);
        registry.register(nether, second);
        assertTrue(registry.isDirty());
        var loaded = LoaderRegistry.load(registry.save(new CompoundTag(), null), null);
        assertEquals(registry.snapshot(), loaded.snapshot());
        assertFalse(loaded.isDirty());
        loaded.register(overworld, first);
        assertFalse(loaded.isDirty());
        loaded.remove(overworld);
        assertTrue(loaded.isDirty());
        assertEquals(second, LoaderRegistry.load(loaded.save(new CompoundTag(), null), null).snapshot().get(nether));
        assertFalse(loaded.snapshot().containsKey(overworld));
    }
}
