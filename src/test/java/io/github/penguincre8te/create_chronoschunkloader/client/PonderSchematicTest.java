package io.github.penguincre8te.create_chronoschunkloader.client;

import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PonderSchematicTest {
    @Test
    void eachSceneHasItsLoaderAndBase() throws Exception {
        for (String tier : new String[] {"andesite", "brass"}) {
            String path = "/assets/createchronoschunkloader/ponder/" + tier + "_loader.nbt";
            try (var input = getClass().getResourceAsStream(path)) {
                assertNotNull(input, path);
                var tag = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
                assertEquals(26, tag.getList("blocks", Tag.TAG_COMPOUND).size());
                assertEquals("createchronoschunkloader:" + tier + "_anchor",
                        tag.getList("palette", Tag.TAG_COMPOUND).getCompound(1).getString("Name"));
            }
        }
    }
}
