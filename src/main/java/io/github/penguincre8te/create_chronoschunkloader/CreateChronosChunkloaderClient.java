package io.github.penguincre8te.create_chronoschunkloader;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import io.github.penguincre8te.create_chronoschunkloader.client.AnchorRenderer;
import io.github.penguincre8te.create_chronoschunkloader.client.ChronosPonder;
import net.createmod.ponder.foundation.PonderIndex;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;

@Mod(value = CreateChronosChunkloader.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = CreateChronosChunkloader.MODID, value = Dist.CLIENT)
public class CreateChronosChunkloaderClient {
    public CreateChronosChunkloaderClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateChronosChunkloader.ANCHOR_ENTITY.get(), AnchorRenderer::new);
    }

    @SubscribeEvent
    static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(AnchorRenderer.ANDESITE_CORE);
        event.register(AnchorRenderer.BRASS_CORE);
        event.register(AnchorRenderer.SHAFT);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            PonderIndex.addPlugin(new ChronosPonder());
            TooltipModifier.REGISTRY.register(CreateChronosChunkloader.ANDESITE_ANCHOR_ITEM.get(), new KineticStats(CreateChronosChunkloader.ANDESITE_ANCHOR.get()));
            TooltipModifier.REGISTRY.register(CreateChronosChunkloader.BRASS_ANCHOR_ITEM.get(), new KineticStats(CreateChronosChunkloader.BRASS_ANCHOR.get()));
        });
        CreateChronosChunkloader.LOGGER.info("HELLO FROM CLIENT SETUP");
        CreateChronosChunkloader.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }
}
