package io.github.penguincre8te.create_chronoschunkloader.client;

import io.github.penguincre8te.create_chronoschunkloader.CreateChronosChunkloader;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Short introductions to charging and powering each loader tier. */
public final class ChronosPonder implements PonderPlugin {
    @Override
    public String getModId() { return CreateChronosChunkloader.MODID; }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.addStoryBoard(id("andesite_anchor"), "andesite_loader", ChronosPonder::andesite);
        helper.addStoryBoard(id("andesite_winder"), "andesite_loader", ChronosPonder::andesite);
        helper.addStoryBoard(id("brass_anchor"), "brass_loader", ChronosPonder::brass);
        helper.addStoryBoard(id("brass_winder"), "brass_loader", ChronosPonder::brass);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateChronosChunkloader.MODID, path);
    }

    private static void andesite(SceneBuilder scene, SceneBuildingUtil util) {
        loader(scene, util, false);
    }

    private static void brass(SceneBuilder scene, SceneBuildingUtil util) {
        loader(scene, util, true);
    }

    private static void loader(SceneBuilder scene, SceneBuildingUtil util, boolean brass) {
        scene.title(brass ? "brass_loader" : "andesite_loader", brass ? "Using the Brass Loader" : "Using the Andesite Loader");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(util.select().position(2, 1, 2), Direction.DOWN);
        scene.idle(10);
        var pos = util.grid().at(2, 1, 2);
        scene.overlay().showText(80).text("A player must place the loader and give it rotational power.").pointAt(util.vector().topOf(pos));
        scene.idle(90);
        scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 60).rightClick()
                .withItem(new ItemStack(brass ? CreateChronosChunkloader.BRASS_WINDER.get() : CreateChronosChunkloader.ANDESITE_WINDER.get()));
        scene.overlay().showText(80).text(brass ? "A Brass Winder sets charge to 24 hours." : "An Andesite Winder sets charge to 12 hours.")
                .pointAt(util.vector().topOf(pos));
        scene.idle(90);
        scene.overlay().showText(100).text(brass ? "Speed selects a footprint from 1x1 to 5x5 chunks." : "Speed selects a footprint of 1x1 or 2x2 chunks.")
                .pointAt(util.vector().topOf(pos));
        scene.idle(110);
        scene.overlay().showText(100).text("Goggles show charge, owner and chunk tickets. Server scheduling may pause the loader.")
                .pointAt(util.vector().topOf(pos));
        scene.idle(110);
        scene.markAsFinished();
    }
}
