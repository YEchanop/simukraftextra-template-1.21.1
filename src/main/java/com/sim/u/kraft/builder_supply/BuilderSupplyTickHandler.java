package com.sim.u.kraft.builder_supply;
import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import com.sim.u.kraft.shop.ShopConfig;
import com.sim.u.kraft.shop.ShopItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.*;

/**
 * 建造材料自动供应处理器。
 * 不再自行监听 tick 事件，改为由 ScheduleManager 按游戏日周期调用 runOnce()。
 */
public class BuilderSupplyTickHandler {

    private static final String DEFAULT_SHOP = "default";
    private int scanCount = 0;

    /**
     * 由 ScheduleManager 调用，执行一次完整的建造材料供应扫描。
     * 执行完毕后不占用任何 tick 资源。
     */
    public void runOnce(MinecraftServer server) {
        scanCount++;
        long totalStart = System.nanoTime();

        try {
            long t0 = System.nanoTime();
            List<ShopItem> shopItems = ShopConfig.loadShop(DEFAULT_SHOP);
            Map<String, ShopItem> shopItemMap = new HashMap<>();
            Set<Item> shopItemSet = new HashSet<>();
            for (ShopItem si : shopItems) {
                if (si.buyPrice() > 0) {
                    shopItemMap.put(si.itemKey(), si);
                    Item item = si.getItem();
                    if (item != null) shopItemSet.add(item);
                }
            }
            long tShop = System.nanoTime() - t0;

            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 第{}次扫描开始: 商店{}个可购物品", scanCount, shopItemMap.size());

            if (shopItemMap.isEmpty()) {
                SimUKraftExtra.LOGGER.warn("[BuilderSupply] 商店中没有可购买的物品！请先在商店管理界面添加物品");
                return;
            }

            double[] totalCost = {0.0};
            int[] itemsBought = {0};
            List<String> missingMaterials = new ArrayList<>();

            long tTaskStart = System.nanoTime();
            long tScan = 0;
            for (ServerLevel level : server.getAllLevels()) {
                if (!level.dimension().location().toString().equals("minecraft:overworld")) continue;
                long tLevelStart = System.nanoTime();
                scanLevel(level, shopItemMap, shopItemSet, totalCost, itemsBought, missingMaterials);
                tScan += System.nanoTime() - tLevelStart;
            }
            long tTasks = System.nanoTime() - tTaskStart;
            long totalTime = System.nanoTime() - totalStart;

            SimUKraftExtra.LOGGER.info("[BuilderSupply-Timing] 总耗时: {}ms, 商店加载: {}ms, 任务获取+扫描: {}ms (其中扫描: {}ms), 任务数将在scanLevel中统计",
                    totalTime / 1_000_000, tShop / 1_000_000, tTasks / 1_000_000, tScan / 1_000_000);

            if (totalCost[0] > 0) {
                Component msg = Component.translatable("message.simukraftextra.builder_supply.broadcast",
                        itemsBought[0], String.format("%.2f", totalCost[0]));
                server.getPlayerList().broadcastSystemMessage(msg, false);
                SimUKraftExtra.LOGGER.info("[BuilderSupply] ✓ 广播消息: 购买{}种, 花费{}金", itemsBought[0], String.format("%.2f", totalCost[0]));
            }

            // 有材料没买齐，在聊天栏提醒玩家
            if (missingMaterials.isEmpty()) return;
            StringBuilder sb = new StringBuilder();
            sb.append("§c[建造材料] §f有 ").append(missingMaterials.size()).append(" 种材料未买齐：");
            for (int i = 0; i < Math.min(missingMaterials.size(), 5); i++) {
                sb.append("\n  §7- ").append(missingMaterials.get(i));
            }
            if (missingMaterials.size() > 5) {
                sb.append("\n  §7... 还有 ").append(missingMaterials.size() - 5).append(" 种");
            }
            sb.append("\n§e输入 /buildersupply 补购材料");
            server.getPlayerList().broadcastSystemMessage(Component.literal(sb.toString()), false);
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 有{}种材料未买齐: {}", missingMaterials.size(), missingMaterials);
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 扫描异常: {}", e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 由 ScheduleManager 调用，使用缓存的数据执行材料供应，避免重复加载和反射遍历。
     */
    public void runWithCachedData(MinecraftServer server,
                                   Map<String, ShopItem> shopItemMap,
                                   Set<Item> shopItemSet,
                                   List<SimuKraftCompat.ActiveBuildTask> cachedTasks) {
        scanCount++;

        try {
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 第{}次扫描（缓存模式）: 商店{}个可购物品, 任务{}个",
                    scanCount, shopItemMap.size(), cachedTasks != null ? cachedTasks.size() : 0);

            if (shopItemMap.isEmpty()) {
                SimUKraftExtra.LOGGER.warn("[BuilderSupply] 商店中没有可购买的物品！请先在商店管理界面添加物品");
                return;
            }

            double[] totalCost = {0.0};
            int[] itemsBought = {0};
            List<String> missingMaterials = new ArrayList<>();

            for (ServerLevel level : server.getAllLevels()) {
                if (!level.dimension().location().toString().equals("minecraft:overworld")) continue;
                scanLevelWithTasks(level, shopItemMap, shopItemSet, cachedTasks, totalCost, itemsBought, missingMaterials);
            }

            if (totalCost[0] > 0) {
                Component msg = Component.translatable("message.simukraftextra.builder_supply.broadcast",
                        itemsBought[0], String.format("%.2f", totalCost[0]));
                server.getPlayerList().broadcastSystemMessage(msg, false);
                SimUKraftExtra.LOGGER.info("[BuilderSupply] ✓ 广播消息: 购买{}种, 花费{}金", itemsBought[0], String.format("%.2f", totalCost[0]));
            }

            // 有材料没买齐，在聊天栏提醒玩家
            if (!missingMaterials.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                sb.append("§c[建造材料] §f有 ").append(missingMaterials.size()).append(" 种材料未买齐：");
                for (int i = 0; i < Math.min(missingMaterials.size(), 5); i++) {
                    sb.append("\n  §7- ").append(missingMaterials.get(i));
                }
                if (missingMaterials.size() > 5) {
                    sb.append("\n  §7... 还有 ").append(missingMaterials.size() - 5).append(" 种");
                }
                sb.append("\n§e输入 /buildersupply 补购材料");
                server.getPlayerList().broadcastSystemMessage(Component.literal(sb.toString()), false);
                SimUKraftExtra.LOGGER.warn("[BuilderSupply] 有{}种材料未买齐: {}", missingMaterials.size(), missingMaterials);
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] 扫描异常: {}", e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 使用缓存的任务数据扫描维度（避免重复反射遍历）。
     * 优化：先按城市收集所有待购买物品，每个城市只扣一次款（减少 SQLite 写入）。
     */
    private void scanLevelWithTasks(ServerLevel level, Map<String, ShopItem> shopItemMap, Set<Item> shopItemSet,
                                     List<SimuKraftCompat.ActiveBuildTask> cachedTasks,
                                     double[] totalCost, int[] itemsBought, List<String> missingMaterials) {
        Set<BlockPos> processedPositions = new HashSet<>();

        long t0 = System.nanoTime();
        List<SimuKraftCompat.ActiveBuildTask> tasks = cachedTasks;
        if (tasks == null || tasks.isEmpty()) {
            tasks = SimuKraftCompat.getActiveBuildTasks(level, shopItemSet);
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 维度{}: 兜底模式，反射获取到{}个活跃建造任务", level.dimension().location(), tasks.size());
        } else {
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 维度{}: 使用缓存的{}个活跃建造任务", level.dimension().location(), tasks.size());
        }
        long tGetTasks = System.nanoTime() - t0;

        long tCollect = 0;
        long tProcess = 0;

        if (!tasks.isEmpty()) {
            // 第一步：按城市收集所有待购买物品（城市 -> 建造点 -> 待购买列表）
            Map<UUID, List<CityPendingBuy>> cityBuysMap = new LinkedHashMap<>();

            long tc0 = System.nanoTime();
            for (SimuKraftCompat.ActiveBuildTask task : tasks) {
                if (task.position() == null || task.cityId() == null) continue;
                processedPositions.add(task.position());
                collectTaskBuys(level, task.position(), task.requiredMaterials(), task.cityId(),
                        shopItemMap, cityBuysMap, missingMaterials);
            }
            tCollect = System.nanoTime() - tc0;

            // 第二步：每个城市只扣一次款，然后发放物品
            long tp0 = System.nanoTime();
            for (Map.Entry<UUID, List<CityPendingBuy>> entry : cityBuysMap.entrySet()) {
                UUID cityId = entry.getKey();
                List<CityPendingBuy> allBuys = entry.getValue();
                processCityBatchBuys(level, cityId, allBuys, totalCost, itemsBought, missingMaterials);
            }
            tProcess = System.nanoTime() - tp0;
        }

        SimUKraftExtra.LOGGER.info("[BuilderSupply-Timing] 维度{}: 获取任务: {}ms, 收集购买: {}ms, 扣款+发放: {}ms, 任务数: {}",
                level.dimension().location(),
                tGetTasks / 1_000_000, tCollect / 1_000_000, tProcess / 1_000_000,
                tasks.size());

        // 注意：兜底扫描（遍历所有城市所有市民）已禁用
        // 精确模式（通过 LEVEL_RUNTIMES）已能可靠获取所有建造任务
        // 如需兜底，玩家可手动执行 /buildersupply 指令
    }

    /**
     * 收集单个任务的待购买物品，汇总到城市级别。
     * 同时收集未满足的材料（商店没上架的）。
     */
    private void collectTaskBuys(ServerLevel level, BlockPos buildPos, Map<Item, Integer> required,
                                  UUID cityId, Map<String, ShopItem> shopItemMap,
                                  Map<UUID, List<CityPendingBuy>> cityBuysMap, List<String> missingMaterials) {
        if (required.isEmpty()) {
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 任务无材料清单（精确模式计算失败），跳过");
            return;
        }

        Map<Item, Integer> available = scanChestMaterials(level, buildPos);
        List<CityPendingBuy> cityBuys = cityBuysMap.computeIfAbsent(cityId, k -> new ArrayList<>());

        for (Map.Entry<Item, Integer> entry : required.entrySet()) {
            Item item = entry.getKey();
            int needed = entry.getValue();
            int have = available.getOrDefault(item, 0);

            if (have >= needed) continue;

            int shortfall = needed - have;
            String itemKey = BuiltInRegistries.ITEM.getKey(item).toString();
            ShopItem shopItem = shopItemMap.get(itemKey);
            if (shopItem == null) {
                // 商店没上架
                String itemName = item.getDefaultInstance().getDisplayName().getString();
                missingMaterials.add(itemName + " (商店未上架, 需" + shortfall + "个)");
                continue;
            }

            double cost = shopItem.buyPriceForQuantity(shortfall);
            if (cost <= 0) continue;

            cityBuys.add(new CityPendingBuy(buildPos, itemKey, shopItem, shortfall, cost));
        }
    }

    /**
     * 城市级批量扣款 + 发放物品。一个城市只扣一次款（减少 SQLite 写入）。
     * 优化：省去 getCityBalance（withdrawCityFunds 内部已做余额检查），减少一次数据库读。
     * 优化：所有物品放完后统一刷新缓存（按建造盒去重），减少多次反射遍历。
     */
    private void processCityBatchBuys(ServerLevel level, UUID cityId, List<CityPendingBuy> allBuys,
                                       double[] totalCost, int[] itemsBought, List<String> missingMaterials) {
        if (allBuys.isEmpty()) return;

        // 计算总花费
        double batchTotalCost = 0.0;
        for (CityPendingBuy cb : allBuys) {
            batchTotalCost += cb.cost;
        }

        // 一次性扣款（只触发一次 SQLite 写入）
        // 注意：withdrawCityFunds 内部已经通过 CityService.withdrawFunds 做了余额检查，
        // 余额不足会返回 false，所以不需要额外调用 getCityBalance（省一次数据库读）
        boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, cityId, null, batchTotalCost, "自动购买建造材料(批量)");
        if (!withdrawSuccess) {
            // 余额不足时，逐个扣款尝试（按顺序能买多少买多少）
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] 城市{}批量扣款失败 ({}金)，尝试逐个扣款", cityId, String.format("%.2f", batchTotalCost));
            double actualCost = 0.0;
            List<CityPendingBuy> bought = new ArrayList<>();
            for (CityPendingBuy cb : allBuys) {
                if (SimuKraftCompat.withdrawCityFunds(level, cityId, null, cb.cost, "自动购买建造材料(批量)")) {
                    actualCost += cb.cost;
                    bought.add(cb);
                } else {
                    // 资金不足，记录没买到的
                    String itemName = cb.shopItem.getItemName();
                    missingMaterials.add(itemName + " (资金不足, 需" + cb.quantity + "个)");
                    break; // 余额不够了，后面的都不买了
                }
            }
            if (bought.isEmpty()) {
                SimUKraftExtra.LOGGER.warn("[BuilderSupply] 城市{}资金不足！扣款全部失败", cityId);
                return;
            }
            allBuys = bought;
            batchTotalCost = actualCost;
        }

        // 发放物品到对应建造点的箱子（记录需要刷新缓存的建造盒）
        Set<BlockPos> dirtyBuildBoxes = new HashSet<>();
        for (CityPendingBuy cb : allBuys) {
            ItemStack toPlace = cb.shopItem.createStack(cb.quantity);
            placeInNearbyChest(level, cb.buildPos, toPlace);
            dirtyBuildBoxes.add(cb.buildPos);
            totalCost[0] += cb.cost;
            itemsBought[0]++;
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] ✓ 已购买 {} x {} (花费{}金) 放入建造点{}",
                    cb.quantity, cb.itemKey, String.format("%.2f", cb.cost), cb.buildPos);
        }

        // 统一刷新缓存（按建造盒去重，避免每个物品都刷新一次）
        for (BlockPos pos : dirtyBuildBoxes) {
            SimuKraftCompat.markMaterialCacheDirty(level, pos);
        }
    }

    /**
     * 城市级待购买记录（一个城市统一扣款后发放）
     */
    private static class CityPendingBuy {
        final BlockPos buildPos;
        final String itemKey;
        final ShopItem shopItem;
        final int quantity;
        final double cost;

        CityPendingBuy(BlockPos buildPos, String itemKey, ShopItem shopItem, int quantity, double cost) {
            this.buildPos = buildPos;
            this.itemKey = itemKey;
            this.shopItem = shopItem;
            this.quantity = quantity;
            this.cost = cost;
        }
    }

    private void scanLevel(ServerLevel level, Map<String, ShopItem> shopItemMap, Set<Item> shopItemSet, double[] totalCost, int[] itemsBought, List<String> missingMaterials) {
        scanLevelWithTasks(level, shopItemMap, shopItemSet, null, totalCost, itemsBought, missingMaterials);
    }

    private static Map<Item, Integer> scanChestMaterials(ServerLevel level, BlockPos center) {
        Map<Item, Integer> materials = new HashMap<>();
        if (center == null) return materials;
        // 与主模组 WorkContainerService.adjacentContainers 保持一致：只扫六面紧贴的容器
        List<BlockPos> adjacent = SimuKraftCompat.getAdjacentContainers(level, center);
        for (BlockPos pos : adjacent) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof Container container) {
                for (int slot = 0; slot < container.getContainerSize(); slot++) {
                    ItemStack stack = container.getItem(slot);
                    if (!stack.isEmpty()) {
                        materials.merge(stack.getItem(), stack.getCount(), Integer::sum);
                    }
                }
            }
        }
        return materials;
    }

    private static void placeInNearbyChest(ServerLevel level, BlockPos center, ItemStack stack) {
        if (stack == null || stack.isEmpty() || center == null) return;
        // 与主模组 WorkContainerService.adjacentContainers 保持一致：只放六面紧贴的容器
        List<BlockPos> adjacent = SimuKraftCompat.getAdjacentContainers(level, center);
        int totalToPlace = stack.getCount();
        int maxStack = stack.getMaxStackSize(); // 通常64
        int placedCount = 0;

        for (BlockPos pos : adjacent) {
            if (stack.isEmpty() || stack.getCount() <= 0) break;
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof Container container) {
                // 先尝试合并到已有的同类物品
                for (int slot = 0; slot < container.getContainerSize() && !stack.isEmpty(); slot++) {
                    ItemStack existing = container.getItem(slot);
                    if (ItemStack.isSameItemSameComponents(existing, stack)) {
                        int canAdd = Math.min(existing.getMaxStackSize() - existing.getCount(), stack.getCount());
                        if (canAdd > 0) {
                            existing.grow(canAdd);
                            stack.shrink(canAdd);
                            placedCount += canAdd;
                        }
                    }
                }
                // 再放入空格子（拆分成多个 maxStack 大小的堆）
                for (int slot = 0; slot < container.getContainerSize() && !stack.isEmpty(); slot++) {
                    ItemStack existing = container.getItem(slot);
                    if (existing.isEmpty()) {
                        int placeNow = Math.min(maxStack, stack.getCount());
                        ItemStack toSet = stack.copy();
                        toSet.setCount(placeNow);
                        container.setItem(slot, toSet);
                        stack.shrink(placeNow);
                        placedCount += placeNow;
                    }
                }
            }
        }

        if (placedCount > 0) {
            SimUKraftExtra.LOGGER.debug("[BuilderSupply] ✓ 已放入箱子 {} x {} / {} (建造点{}相邻容器)",
                    placedCount, BuiltInRegistries.ITEM.getKey(stack.getItem()), totalToPlace, center);
        }
        if (stack.getCount() > 0) {
            SimUKraftExtra.LOGGER.warn("[BuilderSupply] ✗ 建造点{}相邻容器已满，剩余 {} x {} 未放置",
                    center, stack.getCount(), BuiltInRegistries.ITEM.getKey(stack.getItem()));
        }
    }
}
