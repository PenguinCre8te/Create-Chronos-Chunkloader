package io.github.penguincre8te.create_chronoschunkloader.scheduling;

import java.util.UUID;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoaderRegistryTest {
    @Test
    void schedulerStateRoundTripsAndContinuesFairly() {
        UUID ownerA = UUID.randomUUID(), ownerB = UUID.randomUUID();
        var a = new ServiceFairSelector.Loader(ownerA, UUID.randomUUID(), 1);
        var b = new ServiceFairSelector.Loader(ownerB, UUID.randomUUID(), 1);
        var first = new ServiceFairSelector(1000);
        for (int i = 0; i < 17; i++) {
            var selected = first.select(List.of(a, b), 1).getFirst();
            first.account(true, Set.of(ownerA, ownerB), Set.of(selected.owner()));
        }
        LoaderRegistry registry = new LoaderRegistry();
        registry.setSchedulerSnapshot(first.snapshot());
        var loaded = LoaderRegistry.load(registry.save(new CompoundTag(), null), null);
        assertEquals(first.snapshot(), loaded.schedulerSnapshot());
        var second = new ServiceFairSelector(1000);
        second.restore(loaded.schedulerSnapshot());
        for (int i = 0; i < 30; i++) {
            var selected = first.select(List.of(a, b), 1);
            assertEquals(selected, second.select(List.of(a, b), 1));
            var active = Set.of(selected.getFirst().owner());
            first.account(true, Set.of(ownerA, ownerB), active);
            second.account(true, Set.of(ownerA, ownerB), active);
        }
    }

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
