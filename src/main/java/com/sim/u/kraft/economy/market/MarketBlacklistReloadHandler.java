package com.sim.u.kraft.economy.market;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

public class MarketBlacklistReloadHandler {
    public static void init() {
        NeoForge.EVENT_BUS.register(new MarketBlacklistReloadHandler());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        MarketBlacklistConfig.load();
        SimUKraftExtra.LOGGER.info("市场黑名单配置已加载");
    }
}