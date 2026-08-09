package com.sim.u.kraft.economy;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 独立经济系统，基于玩家UUID管理余额。
 * 使用 SavedData 持久化到世界数据中。
 */
public class EconomyService extends SavedData {

    private static final String DATA_NAME = "simukraftextra_economy";
    private final Map<UUID, Double> balances = new HashMap<>();

    private static EconomyService get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(EconomyService::create, EconomyService::load, null),
                DATA_NAME);
    }

    private static EconomyService create() {
        return new EconomyService();
    }

    private static EconomyService load(CompoundTag tag, HolderLookup.Provider provider) {
        EconomyService es = new EconomyService();
        CompoundTag balTag = tag.getCompound("balances");
        for (String key : balTag.getAllKeys()) {
            try {
                UUID id = UUID.fromString(key);
                es.balances.put(id, balTag.getDouble(key));
            } catch (IllegalArgumentException ignored) {}
        }
        return es;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag balTag = new CompoundTag();
        for (Map.Entry<UUID, Double> e : balances.entrySet()) {
            balTag.putDouble(e.getKey().toString(), e.getValue());
        }
        tag.put("balances", balTag);
        return tag;
    }

    // ---- Public API ----

    public static double getBalance(ServerPlayer player) {
        return getBalance(player.serverLevel(), player.getUUID());
    }

    public static double getBalance(ServerLevel level, UUID playerId) {
        EconomyService es = get(level);
        return es.balances.getOrDefault(playerId, 0.0);
    }

    public static boolean withdraw(ServerPlayer player, double amount, String reason) {
        return withdraw(player.serverLevel(), player.getUUID(), amount, reason);
    }

    public static boolean withdraw(ServerLevel level, UUID playerId, double amount, String reason) {
        if (amount <= 0) return true;
        EconomyService es = get(level);
        double current = es.balances.getOrDefault(playerId, 0.0);
        if (current < amount) {
            SimUKraftExtra.LOGGER.debug("[Economy] 余额不足: {} 需要 {} 仅有 {}", playerId, amount, current);
            return false;
        }
        es.balances.put(playerId, current - amount);
        es.setDirty();
        SimUKraftExtra.LOGGER.info("[Economy] 扣款: {} -{} ({})", playerId, amount, reason);
        return true;
    }

    public static void deposit(ServerPlayer player, double amount, String reason) {
        deposit(player.serverLevel(), player.getUUID(), amount, reason);
    }

    public static void deposit(ServerLevel level, UUID playerId, double amount, String reason) {
        if (amount <= 0) return;
        EconomyService es = get(level);
        double current = es.balances.getOrDefault(playerId, 0.0);
        es.balances.put(playerId, current + amount);
        es.setDirty();
        SimUKraftExtra.LOGGER.info("[Economy] 存款: {} +{} ({})", playerId, amount, reason);
    }

    public static void setBalance(ServerLevel level, UUID playerId, double amount) {
        EconomyService es = get(level);
        es.balances.put(playerId, amount);
        es.setDirty();
    }
}
