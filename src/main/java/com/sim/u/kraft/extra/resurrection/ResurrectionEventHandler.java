package com.sim.u.kraft.extra.resurrection;

import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

@EventBusSubscriber(modid = "simukraftextra")
public class ResurrectionEventHandler {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!SimuKraftCompat.isCitizenEntity(entity)) {
            return;
        }
        if (!(entity instanceof Mob mobEntity)) {
            return;
        }

        Object citizenData = null;
        try {
            Class<?> citizenServiceClass = Class.forName("common.cn.kafei.simukraft.citizen.CitizenService");
            java.lang.reflect.Method findCitizenMethod = citizenServiceClass.getMethod("findCitizen", ServerLevel.class, java.util.UUID.class);
            Object optionalCitizen = findCitizenMethod.invoke(null, serverLevel, entity.getUUID());
            if (optionalCitizen instanceof java.util.Optional<?> opt) {
                if (opt.isPresent()) {
                    citizenData = opt.get();
                }
            }
        } catch (Exception e) {
        }

        if (citizenData != null) {
            CitizenRevivalService.createDeathChest(serverLevel, mobEntity, citizenData);
        }
    }
}
