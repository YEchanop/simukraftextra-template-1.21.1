package com.sim.u.kraft.road;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class RoadUndoStack {

    private static final int DEFAULT_MAX_DEPTH = 10;
    private static final ConcurrentMap<UUID, PlayerUndoState> playerStates = new ConcurrentHashMap<>();

    public record UndoEntry(
            String description,
            Map<BlockPos, BlockState> placedBlocks,
            Map<BlockPos, BlockState> overwrittenBlocks,
            UUID cityId,
            double baseCost,
            double materialCost,
            Map<Item, Integer> playerMaterialsConsumed
    ) {
        public int size() {
            return placedBlocks.size();
        }
        public double totalCost() {
            return baseCost + materialCost;
        }
    }

    private static class PlayerUndoState {
        final LinkedList<UndoEntry> undoStack = new LinkedList<>();
    }

    public static void push(ServerPlayer player, String description,
                            Map<BlockPos, BlockState> placedBlocks,
                            Map<BlockPos, BlockState> overwrittenBlocks,
                            UUID cityId, double baseCost, double materialCost,
                            Map<Item, Integer> playerMaterialsConsumed) {
        UUID playerId = player.getUUID();
        PlayerUndoState state = playerStates.computeIfAbsent(playerId, k -> new PlayerUndoState());

        state.undoStack.addFirst(new UndoEntry(description,
                Map.copyOf(placedBlocks), Map.copyOf(overwrittenBlocks),
                cityId, baseCost, materialCost,
                playerMaterialsConsumed != null ? Map.copyOf(playerMaterialsConsumed) : Map.of()));

        while (state.undoStack.size() > DEFAULT_MAX_DEPTH) {
            state.undoStack.removeLast();
        }
    }

    public static boolean canUndo(ServerPlayer player) {
        PlayerUndoState state = playerStates.get(player.getUUID());
        return state != null && !state.undoStack.isEmpty();
    }

    public static class UndoResult {
        public final int blocksRestored;
        public final int mismatchedBlocks;
        public final int repairedBlocks;
        public final double repairCost;
        public final boolean success;
        public final String failReason;
        public UndoResult(int blocksRestored, int mismatchedBlocks, int repairedBlocks,
                          double repairCost, boolean success, String failReason) {
            this.blocksRestored = blocksRestored;
            this.mismatchedBlocks = mismatchedBlocks;
            this.repairedBlocks = repairedBlocks;
            this.repairCost = repairCost;
            this.success = success;
            this.failReason = failReason;
        }
    }

    private static List<Map.Entry<BlockPos, BlockState>> findMismatches(ServerLevel level,
                                                                         Map<BlockPos, BlockState> placedBlocks) {
        List<Map.Entry<BlockPos, BlockState>> mismatches = new ArrayList<>();
        for (Map.Entry<BlockPos, BlockState> e : placedBlocks.entrySet()) {
            BlockPos pos = e.getKey();
            BlockState expected = e.getValue();
            BlockState current = level.getBlockState(pos);
            if (!current.equals(expected)) {
                mismatches.add(e);
            }
        }
        return mismatches;
    }

    private static Map<Item, Integer> mismatchesToItems(List<Map.Entry<BlockPos, BlockState>> mismatches) {
        Map<Item, Integer> items = new HashMap<>();
        for (Map.Entry<BlockPos, BlockState> e : mismatches) {
            BlockState state = e.getValue();
            Item item = state.getBlock().asItem();
            if (item == null || item == net.minecraft.world.item.Items.AIR) continue;
            items.merge(item, 1, Integer::sum);
        }
        return items;
    }

    private static class RepairResult {
        final boolean success;
        final int repaired;
        final double cost;
        final String error;
        RepairResult(boolean success, int repaired, double cost, String error) {
            this.success = success;
            this.repaired = repaired;
            this.cost = cost;
            this.error = error;
        }
    }

    private static RepairResult repairMismatches(ServerLevel level, UUID playerId, UUID cityId,
                                                  List<Map.Entry<BlockPos, BlockState>> mismatches) {
        if (mismatches.isEmpty()) return new RepairResult(true, 0, 0, null);

        Map<Item, Integer> itemNeeds = mismatchesToItems(mismatches);
        double repairCost = 0;

        if (!itemNeeds.isEmpty()) {
            if (cityId == null) {
                return new RepairResult(false, 0, 0, "无法找到城市信息以购买补充方块");
            }
            Optional<com.sim.u.kraft.feeding.SimuKraftCompat.CityInfo> cityOpt =
                    com.sim.u.kraft.feeding.SimuKraftCompat.findPlayerCity(level, playerId);
            if (cityOpt.isEmpty()) {
                return new RepairResult(false, 0, 0, "无法找到城市信息以购买补充方块");
            }
            String cityName = cityOpt.get().cityName();

            try {
                java.util.List<com.sim.u.kraft.shop.ShopItem> shopItems =
                        com.sim.u.kraft.shop.ShopConfig.loadShop("default");
                java.util.Map<String, com.sim.u.kraft.shop.ShopItem> shopItemMap = new java.util.HashMap<>();
                for (com.sim.u.kraft.shop.ShopItem si : shopItems) {
                    shopItemMap.put(si.itemKey(), si);
                }

                for (Map.Entry<Item, Integer> entry : itemNeeds.entrySet()) {
                    String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(entry.getKey()).toString();
                    com.sim.u.kraft.shop.ShopItem shopItem = shopItemMap.get(itemKey);
                    if (shopItem == null || shopItem.buyPrice() <= 0) {
                        return new RepairResult(false, 0, repairCost,
                                "商店未上架补充材料: " + itemKey + "，无法购买");
                    }
                    com.sim.u.kraft.shop.ShopService.BuyResult result =
                            com.sim.u.kraft.shop.ShopService.buyItemForCity(level, cityId, cityName, shopItem, entry.getValue());
                    if (!result.success()) {
                        return new RepairResult(false, 0, repairCost,
                                "购买补充材料失败(" + itemKey + "×" + entry.getValue() + "): " + result.errorMessage());
                    }
                    double paid = result.totalCost();
                    repairCost += paid;
                }
            } catch (Exception e) {
                return new RepairResult(false, 0, repairCost,
                        "购买补充材料异常: " + e.getMessage());
            }
        }

        int repaired = 0;
        for (Map.Entry<BlockPos, BlockState> e : mismatches) {
            level.setBlock(e.getKey(), e.getValue(), 3);
            repaired++;
        }
        return new RepairResult(true, repaired, repairCost, null);
    }

    public static UndoResult undoWithVerification(ServerPlayer player) {
        UUID playerId = player.getUUID();
        PlayerUndoState state = playerStates.get(playerId);
        if (state == null || state.undoStack.isEmpty()) {
            return new UndoResult(0, 0, 0, 0, false, "无可撤销的操作");
        }

        UndoEntry entry = state.undoStack.getFirst();
        ServerLevel level = player.serverLevel();

        List<Map.Entry<BlockPos, BlockState>> mismatches = findMismatches(level, entry.placedBlocks());
        int repairedBlocks = 0;
        double repairCost = 0;

        if (!mismatches.isEmpty()) {
            RepairResult rr = repairMismatches(level, playerId, entry.cityId(), mismatches);
            if (!rr.success) {
                String reason = String.format("建筑有 %d 个方块缺失/被改动，且补充失败: %s",
                        mismatches.size(), rr.error);
                return new UndoResult(0, mismatches.size(), 0, rr.cost, false, reason);
            }
            repairedBlocks = rr.repaired;
            repairCost = rr.cost;
            if (repairCost > 0) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§7已购买补充材料 " + repairedBlocks + " 个，花费 ￥" + String.format("%.1f", repairCost)));
            }
        }

        state.undoStack.removeFirst();

        // 1. 恢复方块
        for (Map.Entry<BlockPos, BlockState> e : entry.placedBlocks().entrySet()) {
            BlockPos pos = e.getKey();
            BlockState original = entry.overwrittenBlocks().get(pos);
            level.setBlock(pos, original != null ? original : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }

        // 2. 返还金币（基础费 + 材料购买费 - 补充材料费）
        double refund = entry.totalCost() - repairCost;
        if (entry.cityId() != null) {
            if (refund > 0) {
                boolean refunded = com.sim.u.kraft.feeding.SimuKraftCompat.depositCityFunds(
                        level, entry.cityId(), player, refund, "撤销道路建造(退款)");
                if (refunded) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                            "§a已返还道路建造费用: ￥" + String.format("%.1f", refund)
                                    + (repairCost > 0 ? "（已扣除补充费 ￥" + String.format("%.1f", repairCost) + "）" : "")));
                }
            } else if (refund < 0) {
                boolean deducted = com.sim.u.kraft.feeding.SimuKraftCompat.withdrawCityFunds(
                        level, entry.cityId(), player, -refund, "撤销道路建造(补差)");
                if (deducted) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                            "§c补充费用高于建造费，已额外扣除: ￥" + String.format("%.1f", -refund)));
                }
            } else {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "§7退款与补充费持平，无额外返还"));
            }
        }

        // 3. 返还玩家背包材料
        if (entry.playerMaterialsConsumed() != null && !entry.playerMaterialsConsumed().isEmpty()) {
            for (Map.Entry<Item, Integer> me : entry.playerMaterialsConsumed().entrySet()) {
                Item item = me.getKey();
                int count = me.getValue();
                ItemStack stack = new ItemStack(item, count);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§a已返还建造材料"));
        }

        SimUKraftExtra.LOGGER.info("[RoadUndo] 撤销: {}, 方块数={}, 补方块={}, 退款={}(扣除补充费{})",
                entry.description(), entry.size(), repairedBlocks, refund, repairCost);
        return new UndoResult(entry.size(), mismatches.size(), repairedBlocks, repairCost, true, null);
    }

    @Deprecated
    public static int undo(ServerPlayer player) {
        UndoResult r = undoWithVerification(player);
        return r.blocksRestored;
    }

    public static String getUndoDescription(ServerPlayer player) {
        PlayerUndoState state = playerStates.get(player.getUUID());
        if (state == null || state.undoStack.isEmpty()) return "";
        return state.undoStack.getFirst().description();
    }

    public static void clear(ServerPlayer player) {
        PlayerUndoState state = playerStates.get(player.getUUID());
        if (state != null) {
            state.undoStack.clear();
        }
    }

    public static void remove(UUID playerId) {
        playerStates.remove(playerId);
    }

    public static int getMaxDepth() {
        return DEFAULT_MAX_DEPTH;
    }

    public static Map<BlockPos, BlockState> captureOriginalStates(ServerLevel level,
                                                                    Collection<BlockPos> positions) {
        Map<BlockPos, BlockState> originalStates = new HashMap<>();
        for (BlockPos pos : positions) {
            originalStates.put(pos, level.getBlockState(pos));
        }
        return originalStates;
    }
}
