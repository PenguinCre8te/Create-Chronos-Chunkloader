package io.github.penguincre8te.create_chronoschunkloader.client;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PonderSchematicTest {
    @Test
    void sceneTranslationsArePresent() throws Exception {
        try (var input = getClass().getResourceAsStream("/assets/createchronoschunkloader/lang/en_us.json")) {
            assertNotNull(input);
            var lang = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String tier : new String[] {"andesite", "brass"}) {
                String prefix = "createchronoschunkloader.ponder." + tier + "_loader.";
                for (String key : new String[] {"header", "text_1", "text_2", "text_3", "text_4"})
                    assertFalse(lang.get(prefix + key).getAsString().isBlank(), prefix + key);
            }
        }
    }

    @Test
    void eachSceneHasItsLoaderAndBase() throws Exception {
        for (String tier : new String[] {"andesite", "brass"}) {
            String path = "/assets/createchronoschunkloader/ponder/" + tier + "_loader.nbt";
            try (var input = getClass().getResourceAsStream(path)) {
                assertNotNull(input, path);
                var tag = NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap());
                assertEquals(26, tag.getList("blocks", Tag.TAG_COMPOUND).size());
                var palette = tag.getList("palette", Tag.TAG_COMPOUND);
                assertEquals("minecraft:snow_block", palette.getCompound(0).getString("Name"));
                assertEquals("minecraft:white_concrete", palette.getCompound(1).getString("Name"));
                assertEquals("createchronoschunkloader:" + tier + "_anchor", palette.getCompound(2).getString("Name"));
                var blocks = tag.getList("blocks", Tag.TAG_COMPOUND);
                for (int i = 0; i < 25; i++) {
                    var block = blocks.getCompound(i);
                    var pos = block.getList("pos", Tag.TAG_INT);
                    assertEquals((pos.getInt(0) + pos.getInt(2)) % 2, block.getInt("state"));
                }
            }
        }
    }
}
