package com.sim.u.kraft.road;

import com.sim.u.kraft.economy.EconomyService;
import com.sim.u.kraft.extra.Config;
import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.road.network.RoadUndoStatePacket;
import com.sim.u.kraft.shop.ShopConfig;
import com.sim.u.kraft.shop.ShopItem;
import com.sim.u.kraft.shop.ShopService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 道路建造服务，从 SimuKraftCompat 提取的独立逻辑。
 * 使用 EconomyService 管理费用，不依赖 Sim-U-Kraft。
 */
public class RoadBuildService {

    public static boolean createRoad(ServerPlayer player, RoadTemplate template,
                                      BlockPos origin, Direction direction, int length,
                                      SlopeMode slopeMode, double slopeAngle,
                                      CurveMode curveMode, double curvature, double arcRadius) {
        try {
            ServerLevel level = player.serverLevel();

            Map<BlockPos, BlockState> blocks = RoadStretchService.generateBlocks(
                    template, origin, direction, length,
                    slopeMode, slopeAngle, curveMode, curvature, arcRadius, level);

            if (blocks.isEmpty()) {
                SimUKraftExtra.LOGGER.warn("[RoadBuild] 生成的道路方块为空");
                return false;
            }

            double baseCost = 0;
            double materialCost = 0;
            Map<Item, Integer> playerMaterialsConsumed = new HashMap<>();

            // 模板基础价格扣款
            baseCost = template.amount() * length;
            if (baseCost > 0) {
                boolean deducted = EconomyService.withdraw(player, baseCost, "道路建造(基础价)");
                if (!deducted) {
                    player.sendSystemMessage(Component.literal(
                            "§c余额不足，需要 ￥" + String.format("%.1f", baseCost)));
                    return false;
                }
                player.sendSystemMessage(Component.literal(
                        "§a扣除基础费用: ￥" + String.format("%.1f", baseCost)));
            }

            // 材料需求检查
            if (Config.ENABLE_ROAD_MATERIAL.get()) {
                Map<Item, Integer> materials = RoadStretchService.calculateItemMaterials(template, length);

                if (Config.ENABLE_ROAD_AUTO_BUY.get()) {
                    // 自动从商店购买（使用玩家余额）
                    PurchaseResult pr = purchaseMaterials(level, player, materials);
                    if (!pr.success) {
                        // 退款
                        if (baseCost > 0) {
                            EconomyService.deposit(player, baseCost, "道路建造(退款)");
                        }
                        player.sendSystemMessage(Component.literal("§c材料购买失败，已退款"));
                        return false;
                    }
                    materialCost = pr.totalCost;
                    if (materialCost > 0) {
                        player.sendSystemMessage(Component.literal(
                                "§a扣除材料购买费用: ￥" + String.format("%.1f", materialCost)));
                    }
                } else {
                    // 检查玩家背包是否有足够材料
                    String missing = checkPlayerMaterials(player, materials);
                    if (missing != null) {
                        if (baseCost > 0) {
                            EconomyService.deposit(player, baseCost, "道路建造(退款)");
                        }
                        player.sendSystemMessage(Component.literal("§c材料不足: " + missing));
                        return false;
                    }
                    playerMaterialsConsumed = consumePlayerMaterials(player, materials);
                }
            }

            // 捕获原始状态并放置方块
            Map<BlockPos, BlockState> originalStates =
                    RoadUndoStack.captureOriginalStates(level, blocks.keySet());

            for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
                level.setBlock(entry.getKey(), entry.getValue(), 3);
            }

            // 推入撤销栈
            String desc = String.format("道路生成: %s %d格 (%d方块)", template.displayName(), length, blocks.size());
            RoadUndoStack.push(player, desc, blocks, originalStates,
                    player.getUUID(), baseCost, materialCost, playerMaterialsConsumed);

            // 同步撤销状态给客户端
            boolean canUndo = RoadUndoStack.canUndo(player);
            String undoDesc = RoadUndoStack.getUndoDescription(player);
            player.connection.send(new RoadUndoStatePacket(canUndo, undoDesc));

            SimUKraftExtra.LOGGER.info("[RoadBuild] 道路建造完成: 模板={}, 方向={}, 长度={}, 方块数={}, 基础费={}, 材料费={}",
                    template.id(), direction.getName(), length, blocks.size(), baseCost, materialCost);
            return true;

        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[RoadBuild] 创建道路任务失败: {}", e.getMessage());
            return false;
        }
    }

    private static class PurchaseResult {
        final boolean success;
        final double totalCost;
        PurchaseResult(boolean success, double totalCost) {
            this.success = success;
            this.totalCost = totalCost;
        }
    }

    private static PurchaseResult purchaseMaterials(ServerLevel level, ServerPlayer player,
                                                     Map<Item, Integer> materials) {
        if (materials == null || materials.isEmpty()) return new PurchaseResult(true, 0);
        double totalCost = 0;
        try {
            List<ShopItem> shopItems = ShopConfig.loadShop("default");
            Map<String, ShopItem> shopItemMap = new HashMap<>();
            for (ShopItem si : shopItems) {
                shopItemMap.put(si.itemKey(), si);
            }

            for (Map.Entry<Item, Integer> entry : materials.entrySet()) {
                String itemKey = BuiltInRegistries.ITEM.getKey(entry.getKey()).toString();
                ShopItem shopItem = shopItemMap.get(itemKey);
                if (shopItem == null || shopItem.buyPrice() <= 0) {
                    SimUKraftExtra.LOGGER.warn("[RoadBuild] 商店中未找到材料: {}", itemKey);
                    continue;
                }
                double price = shopItem.buyPrice() * entry.getValue();
                boolean withdrawn = EconomyService.withdraw(player, price, "购买材料: " + itemKey);
                if (!withdrawn) {
                    SimUKraftExtra.LOGGER.warn("[RoadBuild] 余额不足购买材料: {} x {}", itemKey, entry.getValue());
                    return new PurchaseResult(false, totalCost);
                }
                totalCost += price;
            }
            return new PurchaseResult(true, totalCost);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[RoadBuild] 购买道路材料异常: {}", e.getMessage());
            return new PurchaseResult(false, totalCost);
        }
    }

    private static String checkPlayerMaterials(ServerPlayer player, Map<Item, Integer> materials) {
        if (materials == null || materials.isEmpty()) return null;
        for (Map.Entry<Item, Integer> entry : materials.entrySet()) {
            int available = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.is(entry.getKey())) {
                    available += stack.getCount();
                }
            }
            if (available < entry.getValue()) {
                String itemName = entry.getKey().getDescription().getString();
                return itemName + " (需要" + entry.getValue() + ", 拥有" + available + ")";
            }
        }
        return null;
    }

    private static Map<Item, Integer> consumePlayerMaterials(ServerPlayer player, Map<Item, Integer> materials) {
        Map<Item, Integer> consumed = new HashMap<>();
        if (materials == null || materials.isEmpty()) return consumed;
        for (Map.Entry<Item, Integer> entry : materials.entrySet()) {
            int remaining = entry.getValue();
            int startedRemaining = remaining;
            for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.is(entry.getKey())) {
                    int take = Math.min(stack.getCount(), remaining);
                    stack.shrink(take);
                    remaining -= take;
                }
            }
            int actuallyConsumed = startedRemaining - remaining;
            if (actuallyConsumed > 0) {
                consumed.put(entry.getKey(), actuallyConsumed);
            }
        }
        return consumed;
    }
}
