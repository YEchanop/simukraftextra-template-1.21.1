package com.sim.u.kraft.extra;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

import com.sim.u.kraft.extra.network.ModNetwork;

@Mod(SimUKraftExtra.MODID)
public class SimUKraftExtra {
    public static final String MODID = "simukraftextra";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Creative Tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SIMUKRAFT_EXTRA_TAB = CREATIVE_MODE_TABS.register("simukraftextra_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.simukraftextra"))
            .icon(() -> new ItemStack(net.minecraft.world.item.Items.CHEST))
            .displayItems((parameters, output) -> {
            })
            .build());

    public SimUKraftExtra(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModNetwork::register);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("HELLO FROM COMMON SETUP");
        com.sim.u.kraft.road.RoadTemplateManager.init(FMLPaths.CONFIGDIR.get());
        com.sim.u.kraft.road.RoadFavorites.init(FMLPaths.CONFIGDIR.get());
        LOGGER.info("RoadTemplateManager 初始化完成，已加载 {} 个道路模板", com.sim.u.kraft.road.RoadTemplateManager.getAll().size());
        if (Config.ENABLE_SHOP_SYSTEM.get()) {
            com.sim.u.kraft.shop.ShopService.init();
            LOGGER.info("商店系统已启用");
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("HELLO from server starting");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        if (Config.ENABLE_SHOP_SYSTEM.get()) {
            com.sim.u.kraft.shop.commands.ShopCommand.register(event.getDispatcher());
        }
        com.sim.u.kraft.road.RoadCommand.register(event.getDispatcher());
    }
}
