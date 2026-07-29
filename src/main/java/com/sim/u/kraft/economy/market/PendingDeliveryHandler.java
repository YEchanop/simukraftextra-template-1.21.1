package com.sim.u.kraft.economy.market;

import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;
import java.util.Optional;

public class PendingDeliveryHandler {

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            deliverPendingItems(player);
        }
    }

    public static void deliverPendingItems(ServerPlayer player) {
        var level = player.serverLevel();
        MarketSavedData data = MarketSavedData.get(level);

        List<MarketSavedData.PendingDelivery> pending = data.getAndClearPendingDeliveries(player.getUUID());
        if (!pending.isEmpty()) {
            for (var delivery : pending) {
                ItemStack stack = new ItemStack(delivery.item(), delivery.quantity());
                player.getInventory().add(stack);
            }
            data.setDirty();
            int itemTypes = pending.size();
            final int finalItemTypes = itemTypes;
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("您收到了 " + finalItemTypes + " 种收购订单的物品"));
        }

        List<MarketSavedData.PendingMoney> pendingMoney = data.getAndClearPendingMoney(player.getUUID());
        if (!pendingMoney.isEmpty()) {
            Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
            if (cityOpt.isPresent()) {
                SimuKraftCompat.CityInfo city = cityOpt.get();
                double totalAmount = 0;
                for (var money : pendingMoney) {
                    boolean success = SimuKraftCompat.depositCityFunds(level, city.cityId(), player, money.amount(), money.reason());
                    if (success) {
                        totalAmount += money.amount();
                    }
                }
                data.setDirty();
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("您收到了 " + totalAmount + " 金拍卖款项"));
            }
        }
    }
}
