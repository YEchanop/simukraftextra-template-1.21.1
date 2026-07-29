package com.sim.u.kraft.citizen_autofeed;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public class CitizenAutoFeedTickHandler {

    private static final long TICK_INTERVAL = 200;
    private long lastTick = 0;

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer() == null) {
            return;
        }

        long currentTick = event.getServer().getTickCount();
        if (currentTick - lastTick < TICK_INTERVAL) {
            return;
        }
        lastTick = currentTick;

        SimUKraftExtra.LOGGER.info("市民自动进食 - 触发检测");
        CitizenAutoFeedService.feedCitizens(event.getServer().overworld());
    }
}
