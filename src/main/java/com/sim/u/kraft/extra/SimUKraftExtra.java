package com.sim.u.kraft.extra;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import com.sim.u.kraft.extra.resurrection.DeathChestBlock;
import com.sim.u.kraft.extra.resurrection.DeathChestBlockEntity;
import com.sim.u.kraft.extra.resurrection.GrimReaperEntity;
import com.sim.u.kraft.extra.resurrection.ResurrectionDollBlock;
import com.sim.u.kraft.extra.resurrection.ResurrectionDollBlockEntity;
import com.sim.u.kraft.extra.resurrection.ResurrectionWandItem;
import com.sim.u.kraft.extra.resurrection.WhistleItem;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredBlock;

import com.sim.u.kraft.extra.network.ModNetwork;
import com.sim.u.kraft.citizen_autofeed.CitizenAutoFeedConfig;

@Mod(SimUKraftExtra.MODID)
public class SimUKraftExtra {
    public static final String MODID = "simukraftextra";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, MODID);

    // Blocks
    public static final DeferredBlock<Block> DEATH_CHEST = BLOCKS.register("death_chest", DeathChestBlock::new);
    public static final DeferredBlock<Block> RESURRECTION_DOLL = BLOCKS.register("resurrection_doll", ResurrectionDollBlock::new);
    public static final DeferredHolder<Item, Item> DEATH_CHEST_ITEM = ITEMS.register("death_chest",
            () -> new BlockItem(DEATH_CHEST.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> RESURRECTION_DOLL_ITEM = ITEMS.register("resurrection_doll",
            () -> new BlockItem(RESURRECTION_DOLL.get(), new Item.Properties()));

    // Items
    public static final DeferredHolder<Item, Item> RESURRECTION_WAND = ITEMS.register("resurrection_wand", ResurrectionWandItem::new);
    public static final DeferredHolder<Item, Item> WHISTLE = ITEMS.register("whistle", WhistleItem::new);

    // Block Entities
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DeathChestBlockEntity>> DEATH_CHEST_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("death_chest", () ->
                    BlockEntityType.Builder.of(DeathChestBlockEntity::new, DEATH_CHEST.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ResurrectionDollBlockEntity>> RESURRECTION_DOLL_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("resurrection_doll", () ->
                    BlockEntityType.Builder.of(ResurrectionDollBlockEntity::new, RESURRECTION_DOLL.get()).build(null));

    // Entities
    public static final DeferredHolder<EntityType<?>, EntityType<GrimReaperEntity>> GRIM_REAPER =
            ENTITIES.register("grim_reaper", () -> EntityType.Builder.of(GrimReaperEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 2.5F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .build("grim_reaper"));

    // Creative Tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SIMUKRAFT_EXTRA_TAB = CREATIVE_MODE_TABS.register("simukraftextra_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.simukraftextra"))
            .icon(() -> new ItemStack(RESURRECTION_WAND.get()))
            .displayItems((parameters, output) -> {
                output.accept(new ItemStack(DEATH_CHEST_ITEM.get()));
                output.accept(new ItemStack(RESURRECTION_DOLL_ITEM.get()));
                output.accept(new ItemStack(RESURRECTION_WAND.get()));
                output.accept(new ItemStack(WHISTLE.get()));
            })
            .build());

    public SimUKraftExtra(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModNetwork::register);
        modEventBus.addListener(this::onEntityAttributeCreation);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ENTITIES.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("HELLO FROM COMMON SETUP");
        com.sim.u.kraft.feeding.SimuKraftCompat.init();
        LOGGER.info("SimuKraftCompat 预初始化完成（已在加载阶段完成反射解析，避免游戏内MSPT尖峰）");
        if (Config.ENABLE_GLOBAL_MARKET.get()) {
            NeoForge.EVENT_BUS.register(new com.sim.u.kraft.economy.market.PendingDeliveryHandler());
            com.sim.u.kraft.economy.market.MarketBlacklistReloadHandler.init();
            LOGGER.info("全球市场已启用");
        }
        // 股票系统：已整合到 ScheduleManager，无需独立 TickHandler
        if (Config.ENABLE_STOCK_SYSTEM.get()) {
            LOGGER.info("股票系统已启用（由ScheduleManager调度，每1游戏日更新价格）");
        }
        if (Config.ENABLE_SHOP_SYSTEM.get()) {
            com.sim.u.kraft.shop.ShopService.init();
            LOGGER.info("商店系统已启用");
        }
        // 拍卖系统：已整合到 ScheduleManager，无需独立 TickHandler
        if (Config.ENABLE_AUCTION.get()) {
            LOGGER.info("拍卖系统已启用（由ScheduleManager调度，到期自动结算）");
        }
        if (Config.ENABLE_CITIZEN_AUTOFEED.get()) {
            CitizenAutoFeedConfig.load();
            LOGGER.info("市民自动进食已启用（由ScheduleManager调度，每1.5游戏日执行一次）");
        }
        if (Config.ENABLE_SHOP_SYSTEM.get() && Config.ENABLE_BUILDER_SUPPLY.get()) {
            LOGGER.info("建造材料自动供应已启用（由ScheduleManager调度，每1游戏日执行一次）");
        }
        // 统一调度管理器：替代独立的 TickHandler，按游戏日周期执行任务
        // 整合：自动喂食、建造供应、股票价格更新、拍卖到期检查
        boolean needScheduler = Config.ENABLE_CITIZEN_AUTOFEED.get()
                || (Config.ENABLE_SHOP_SYSTEM.get() && Config.ENABLE_BUILDER_SUPPLY.get())
                || Config.ENABLE_STOCK_SYSTEM.get()
                || Config.ENABLE_AUCTION.get();
        if (needScheduler) {
            NeoForge.EVENT_BUS.register(new com.sim.u.kraft.extra.scheduler.ScheduleManager());
            LOGGER.info("ScheduleManager 已注册（整合喂食/建造供应/股票/拍卖，统一调度）");
        }
    }

    private void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(GRIM_REAPER.get(), GrimReaperEntity.createAttributes().build());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        com.sim.u.kraft.feeding.commands.FeedCommand.register(event.getDispatcher());
        if (Config.ENABLE_GLOBAL_MARKET.get()) {
            com.sim.u.kraft.economy.market.BuyOrderCommand.register(event.getDispatcher());
            com.sim.u.kraft.economy.market.CancelBuyOrderCommand.register(event.getDispatcher());
            com.sim.u.kraft.economy.market.MarketReloadCommand.register(event.getDispatcher());
        }
        if (Config.ENABLE_SHOP_SYSTEM.get()) {
            com.sim.u.kraft.shop.commands.ShopCommand.register(event.getDispatcher());
        }
        if (Config.ENABLE_SHOP_SYSTEM.get() && Config.ENABLE_BUILDER_SUPPLY.get()) {
            com.sim.u.kraft.builder_supply.commands.BuilderSupplyCommand.register(event.getDispatcher());
        }
    }
}
