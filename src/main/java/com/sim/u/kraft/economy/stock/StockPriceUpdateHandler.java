package com.sim.u.kraft.economy.stock;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class StockPriceUpdateHandler {

    private long lastCheckedTick = 0;
    private static final int UPDATE_INTERVAL = 24000;

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer() == null) return;
        
        long currentTick = event.getServer().getTickCount();
        
        if (lastCheckedTick != 0 && currentTick - lastCheckedTick < UPDATE_INTERVAL) {
            return;
        }
        lastCheckedTick = currentTick;
        
        if (currentTick % UPDATE_INTERVAL == 0) {
            StockService.updateDailyPrices(event.getServer().overworld());
        }
    }
}