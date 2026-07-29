package com.sim.u.kraft.economy.market;

import com.sim.u.kraft.extra.Config;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class AuctionTickHandler {

    private long lastCheckedTick = 0;

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer() == null) return;

        long currentTick = event.getServer().getTickCount();
        int interval = Config.AUCTION_END_CHECK_INTERVAL.get();

        if (lastCheckedTick != 0 && currentTick - lastCheckedTick < interval) {
            return;
        }
        lastCheckedTick = currentTick;

        MarketService.checkExpiredAuctions(event.getServer().overworld());
    }
}
