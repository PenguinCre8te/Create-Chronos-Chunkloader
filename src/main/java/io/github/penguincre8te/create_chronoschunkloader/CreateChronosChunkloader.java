package io.github.penguincre8te.create_chronoschunkloader;

import org.slf4j.Logger;
import com.simibubi.create.api.stress.BlockStressValues;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlock;
import io.github.penguincre8te.create_chronoschunkloader.anchor.AnchorBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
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
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredBlock<AnchorBlock> ANDESITE_ANCHOR = BLOCKS.register("andesite_anchor", () -> new AnchorBlock(BlockBehaviour.Properties.of().strength(3.0f).noOcclusion(), false));
    public static final DeferredBlock<AnchorBlock> BRASS_ANCHOR = BLOCKS.register("brass_anchor", () -> new AnchorBlock(BlockBehaviour.Properties.of().strength(3.0f).noOcclusion(), true));
    public static final DeferredItem<BlockItem> ANDESITE_ANCHOR_ITEM = ITEMS.registerSimpleBlockItem("andesite_anchor", ANDESITE_ANCHOR);
    public static final DeferredItem<BlockItem> BRASS_ANCHOR_ITEM = ITEMS.registerSimpleBlockItem("brass_anchor", BRASS_ANCHOR);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AnchorBlockEntity>> ANCHOR_ENTITY = BLOCK_ENTITIES.register("anchor", () -> BlockEntityType.Builder.of(AnchorBlockEntity::new, ANDESITE_ANCHOR.get(), BRASS_ANCHOR.get()).build(null));
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredBlock<Block> EXAMPLE_BLOCK = BLOCKS.registerSimpleBlock("example_block", BlockBehaviour.Properties.of().mapColor(MapColor.STONE));
    public static final DeferredItem<BlockItem> EXAMPLE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("example_block", EXAMPLE_BLOCK);

    public static final DeferredItem<Item> EXAMPLE_ITEM = ITEMS.registerSimpleItem("example_item", new Item.Properties().food(new FoodProperties.Builder()
            .alwaysEdible().nutrition(1).saturationModifier(2f).build()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CHRONOS_TAB = CREATIVE_MODE_TABS.register("chronos_anchor", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.createchronoschunkloader")) 
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> ANDESITE_ANCHOR_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(ANDESITE_ANCHOR_ITEM.get());
                output.accept(BRASS_ANCHOR_ITEM.get());
            }).build());

    public CreateChronosChunkloader(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerTickets);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);

        modEventBus.addListener(this::addCreative);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void registerTickets(RegisterTicketControllersEvent event) {
        event.register(TICKETS);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(ANDESITE_ANCHOR.get(), () -> 2.0);
            BlockStressValues.IMPACTS.register(BRASS_ANCHOR.get(), () -> 16.0);
        });
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ANDESITE_ANCHOR_ITEM);
            event.accept(BRASS_ANCHOR_ITEM);
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }
}
