package io.github.penguincre8te.create_chronoschunkloader;

import org.slf4j.Logger;
import com.simibubi.create.api.stress.BlockStressValues;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlock;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlockEntity;
import io.github.penguincre8te.create_chronoschunkloader.anchor.WinderItem;
import io.github.penguincre8te.create_chronoschunkloader.scheduling.LoadedSchedulerEvents;
import io.github.penguincre8te.create_chronoschunkloader.scheduling.LoaderWakeEvents;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import io.github.penguincre8te.create_chronoschunkloader.anchor.TicketCommands;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(CreateChronosChunkloader.MODID)
public class CreateChronosChunkloader {
    public static final String MODID = "createchronoschunkloader";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final TicketController TICKETS = new TicketController(ResourceLocation.fromNamespaceAndPath(MODID, "anchor"), (level, helper) -> {
        helper.getBlockTickets().keySet().forEach(helper::removeAllTickets);
        helper.getEntityTickets().keySet().forEach(helper::removeAllTickets);
    });
    public static final TicketController WAKE_TICKETS = new TicketController(ResourceLocation.fromNamespaceAndPath(MODID, "wake"), (level, helper) -> {
        helper.getBlockTickets().keySet().forEach(helper::removeAllTickets);
        helper.getEntityTickets().keySet().forEach(helper::removeAllTickets);
    });
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredBlock<AnchorBlock> ANDESITE_ANCHOR = BLOCKS.register("andesite_anchor", () -> new AnchorBlock(BlockBehaviour.Properties.of().strength(3.0f).noOcclusion(), false));
    public static final DeferredBlock<AnchorBlock> BRASS_ANCHOR = BLOCKS.register("brass_anchor", () -> new AnchorBlock(BlockBehaviour.Properties.of().strength(3.0f).noOcclusion(), true));
    public static final DeferredItem<BlockItem> ANDESITE_ANCHOR_ITEM = ITEMS.registerSimpleBlockItem("andesite_anchor", ANDESITE_ANCHOR);
    public static final DeferredItem<BlockItem> BRASS_ANCHOR_ITEM = ITEMS.registerSimpleBlockItem("brass_anchor", BRASS_ANCHOR);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AnchorBlockEntity>> ANCHOR_ENTITY = BLOCK_ENTITIES.register("anchor", () -> BlockEntityType.Builder.of(AnchorBlockEntity::new, ANDESITE_ANCHOR.get(), BRASS_ANCHOR.get()).build(null));
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredItem<WinderItem> ANDESITE_WINDER = ITEMS.register("andesite_winder", () -> new WinderItem(new Item.Properties().stacksTo(1), AnchorBlockEntity.FULL_CHARGE_TICKS / 2));
    public static final DeferredItem<WinderItem> BRASS_WINDER = ITEMS.register("brass_winder", () -> new WinderItem(new Item.Properties().stacksTo(1), AnchorBlockEntity.FULL_CHARGE_TICKS));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CHRONOS_TAB = CREATIVE_MODE_TABS.register("chronos_anchor", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.createchronoschunkloader")) 
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> ANDESITE_ANCHOR_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(ANDESITE_ANCHOR_ITEM.get());
                output.accept(BRASS_ANCHOR_ITEM.get());
                output.accept(ANDESITE_WINDER.get());
                output.accept(BRASS_WINDER.get());
            }).build());

    public CreateChronosChunkloader(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerTickets);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(TicketCommands::register);
        NeoForge.EVENT_BUS.addListener(LoadedSchedulerEvents::onTick);
        NeoForge.EVENT_BUS.addListener(LoadedSchedulerEvents::onStop);
        NeoForge.EVENT_BUS.addListener(LoadedSchedulerEvents::onStopping);
        NeoForge.EVENT_BUS.addListener(LoaderWakeEvents::onTick);
        NeoForge.EVENT_BUS.addListener(LoaderWakeEvents::onStopping);
        NeoForge.EVENT_BUS.addListener(LoaderWakeEvents::onStopped);

        modEventBus.addListener(this::addCreative);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void registerTickets(RegisterTicketControllersEvent event) {
        event.register(TICKETS);
        event.register(WAKE_TICKETS);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(ANDESITE_ANCHOR.get(), () -> 2.0);
            BlockStressValues.IMPACTS.register(BRASS_ANCHOR.get(), () -> 16.0);
        });
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ANDESITE_ANCHOR_ITEM);
            event.accept(BRASS_ANCHOR_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ANDESITE_WINDER);
            event.accept(BRASS_WINDER);
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }
}
