package com.sim.u.kraft.extra.scheduler;

import com.sim.u.kraft.extra.Config;
import com.sim.u.kraft.extra.SimUKraftExtra;
import com.sim.u.kraft.builder_supply.BuilderSupplyTickHandler;
import com.sim.u.kraft.citizen_autofeed.CitizenAutoFeedService;
import com.sim.u.kraft.economy.market.MarketService;
import com.sim.u.kraft.economy.stock.StockService;
import com.sim.u.kraft.feeding.SimuKraftCompat;
import com.sim.u.kraft.shop.ShopConfig;
import com.sim.u.kraft.shop.ShopItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 轻量级调度管理器。
 *
 * 性能优化：
 * - 商店物品缓存，避免每次从磁盘读取 JSON
 * - 任务检测和材料供应复用同一份数据，避免重复反射遍历
 * - 空闲时零开销（无建造任务时只做极轻量检测）
 * - 交错调度：各功能触发时间错开，避免同一 tick 多个重操作
 * - 单 tick 限制：同一 tick 最多执行一个重操作，降低瞬时峰值
 */
public class ScheduleManager {

    /** Minecraft 1天 = 24000 tick */
    private static final long TICKS_PER_DAY = 24000L;
    /** 自动喂食间隔：1.5 游戏日 */
    private static final long FEED_INTERVAL = (long) (TICKS_PER_DAY * 1.5);
    /** 活跃任务检测间隔：每 200 tick (10秒) 检查一次，减少反射开销 */
    private static final long TASK_CHECK_INTERVAL = 200L;
    /** 商店缓存有效期：12000 tick (10分钟)，商店数据变化不频繁 */
    private static final long SHOP_CACHE_TTL = 12000L;
    /** 股票价格更新间隔：24000 tick (1游戏日) */
    private static final long STOCK_UPDATE_INTERVAL = 24000L;
    /** 重操作冷却期：任意重操作后 20 tick 内不执行其他重操作，防止挤在一起 */
    private static final long HEAVY_TASK_COOLDOWN = 20L;

    /** 交错偏移量：各功能错开执行，避免同 tick 峰值 */
    private static final long FEED_OFFSET = 0L;
    private static final long STOCK_OFFSET = 500L;
    private static final long AUCTION_OFFSET = 1000L;
    private static final long TASK_CHECK_OFFSET = 100L;

    private long lastFeedTick = -FEED_INTERVAL;
    private long lastTaskCheckTick = -TASK_CHECK_OFFSET;
    private long lastStockUpdateTick = -STOCK_OFFSET;
    private long lastAuctionCheckTick = -AUCTION_OFFSET;

    private final BuilderSupplyTickHandler builderSupplyHandler = new BuilderSupplyTickHandler();

    private boolean feedRunning = false;
    private boolean buildSupplyRunning = false;
    private boolean heavyTaskThisTick = false;
    private boolean hasActiveBuildTasks = false;
    private long lastHeavyTaskTick = -HEAVY_TASK_COOLDOWN;

    /** 缓存的待供应任务列表（检测到后延迟到下一个 tick 执行，避免单 tick 过载） */
    private List<SimuKraftCompat.ActiveBuildTask> pendingSupplyTasks = null;
    private CachedShopData pendingSupplyShopData = null;
    /** 延迟执行的 tick 计数（检测后至少等待 1 tick 再执行供应） */
    private long supplyExecuteAtTick = -1;

    /** 缓存的商店物品数据（避免重复从磁盘读取） */
    private CachedShopData cachedShopData = null;
    /** 缓存的活跃建造任务（检测和供应复用） */
    private List<SimuKraftCompat.ActiveBuildTask> cachedBuildTasks = null;
    /** 上次缓存的游戏时间（用于缓存失效） */
    private long lastCacheGameTime = 0;
    /** 已触发过供应的任务集合（避免重复触发） */
    private final Set<BlockPos> suppliedBuildPositions = new HashSet<>();

    /**
     * 商店物品缓存数据
     */
    private static class CachedShopData {
        final Map<String, ShopItem> itemMap;
        final Set<Item> itemSet;
        CachedShopData(Map<String, ShopItem> itemMap, Set<Item> itemSet) {
            this.itemMap = itemMap;
            this.itemSet = itemSet;
        }
    }

    /**
     * 获取缓存的商店数据，缓存有效期为 12000 tick（10分钟）。
     * 商店数据变化不频繁，延长缓存减少磁盘IO。
     */
    private CachedShopData getOrLoadShopData(long currentGameTime) {
        if (cachedShopData == null || currentGameTime - lastCacheGameTime > SHOP_CACHE_TTL) {
            Map<String, ShopItem> itemMap = new HashMap<>();
            Set<Item> itemSet = new HashSet<>();
            try {
                List<ShopItem> shopItems = ShopConfig.loadShop("default");
                for (ShopItem si : shopItems) {
                    if (si.buyPrice() > 0) {
                        itemMap.put(si.itemKey(), si);
                        Item item = si.getItem();
                        if (item != null) itemSet.add(item);
                    }
                }
            } catch (Exception ignored) {}
            cachedShopData = new CachedShopData(itemMap, itemSet);
            lastCacheGameTime = currentGameTime;
            SimUKraftExtra.LOGGER.debug("[Schedule] 刷新商店缓存: {}个可购物品", itemMap.size());
        }
        return cachedShopData;
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer() == null) return;

        long currentTick = event.getServer().getTickCount();
        heavyTaskThisTick = false;
        boolean inCooldown = currentTick - lastHeavyTaskTick < HEAVY_TASK_COOLDOWN;

        // ======== 延迟执行：建造材料供应（检测到任务后至少等待 1 tick 再执行） ========
        if (!inCooldown && !heavyTaskThisTick && pendingSupplyTasks != null
                && currentTick >= supplyExecuteAtTick && !buildSupplyRunning) {
            List<SimuKraftCompat.ActiveBuildTask> tasks = pendingSupplyTasks;
            CachedShopData shopData = pendingSupplyShopData;
            pendingSupplyTasks = null;
            pendingSupplyShopData = null;
            buildSupplyRunning = true;
            heavyTaskThisTick = true;
            lastHeavyTaskTick = currentTick;
            try {
                if (shopData.itemMap.isEmpty()) {
                    SimUKraftExtra.LOGGER.warn("[Schedule] 商店中没有可购买的物品，跳过材料供应");
                } else {
                    builderSupplyHandler.runWithCachedData(
                            event.getServer(), shopData.itemMap, shopData.itemSet, tasks);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("[Schedule] 建造供应异常: {}", e.getMessage());
            } finally {
                buildSupplyRunning = false;
            }
            return; // 本 tick 不再执行其他重操作
        }

        // ======== 自动喂食：每1.5游戏日执行一次 ========
        if (!inCooldown && Config.ENABLE_CITIZEN_AUTOFEED.get() && !feedRunning
                && currentTick - lastFeedTick >= FEED_INTERVAL
                && (currentTick + FEED_OFFSET) % 1000 == 0) {
            lastFeedTick = currentTick;
            lastHeavyTaskTick = currentTick;
            feedRunning = true;
            heavyTaskThisTick = true;
            try {
                SimUKraftExtra.LOGGER.info("[Schedule] 触发自动喂食 (tick={}, 间隔={}tick/1.5天)",
                        currentTick, FEED_INTERVAL);
                CitizenAutoFeedService.feedCitizens(event.getServer().overworld());
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("[Schedule] 自动喂食异常: {}", e.getMessage());
            } finally {
                feedRunning = false;
            }
            return; // 本 tick 不再执行其他重操作
        }

        // ======== 股票价格每日更新 ========
        if (!inCooldown && !heavyTaskThisTick && Config.ENABLE_STOCK_SYSTEM.get()
                && currentTick - lastStockUpdateTick >= STOCK_UPDATE_INTERVAL
                && (currentTick + STOCK_OFFSET) % 1000 == 0) {
            lastStockUpdateTick = currentTick;
            lastHeavyTaskTick = currentTick;
            heavyTaskThisTick = true;
            try {
                StockService.updateDailyPrices(event.getServer().overworld());
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("[Schedule] 股票价格更新异常: {}", e.getMessage());
            }
            return;
        }

        // ======== 拍卖到期检查 ========
        if (!heavyTaskThisTick && Config.ENABLE_AUCTION.get()
                && currentTick - lastAuctionCheckTick >= Config.AUCTION_END_CHECK_INTERVAL.get()
                && (currentTick + AUCTION_OFFSET) % 200 == 0) {
            lastAuctionCheckTick = currentTick;
            // 拍卖检查通常很快，不标记为 heavyTask
            try {
                MarketService.checkExpiredAuctions(event.getServer().overworld());
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("[Schedule] 拍卖到期检查异常: {}", e.getMessage());
            }
        }

        // ======== 建造供应：检测到新建筑任务时触发（检测和供应拆分到不同 tick） ========
        if (!inCooldown && !heavyTaskThisTick && Config.ENABLE_SHOP_SYSTEM.get() && Config.ENABLE_BUILDER_SUPPLY.get()) {
            if (currentTick - lastTaskCheckTick >= TASK_CHECK_INTERVAL
                    && (currentTick + TASK_CHECK_OFFSET) % 200 == 0) {
                lastTaskCheckTick = currentTick;
                boolean hadTasks = hasActiveBuildTasks;

                CachedShopData shopData = getOrLoadShopData(currentTick);
                try {
                    cachedBuildTasks = SimuKraftCompat.getActiveBuildTasks(
                            event.getServer().overworld(), shopData.itemSet);
                    hasActiveBuildTasks = !cachedBuildTasks.isEmpty();

                    // 找出尚未供应过的新任务
                    List<SimuKraftCompat.ActiveBuildTask> newTasks = new ArrayList<>();
                    for (SimuKraftCompat.ActiveBuildTask task : cachedBuildTasks) {
                        if (task.position() != null && !suppliedBuildPositions.contains(task.position())) {
                            newTasks.add(task);
                        }
                    }

                    // 清理已完成的任务
                    Set<BlockPos> activePositions = new HashSet<>();
                    for (SimuKraftCompat.ActiveBuildTask task : cachedBuildTasks) {
                        if (task.position() != null) activePositions.add(task.position());
                    }
                    suppliedBuildPositions.retainAll(activePositions);

                    if (!newTasks.isEmpty()) {
                        SimUKraftExtra.LOGGER.info("[Schedule] 检测到{}个新建造任务，延迟到下一 tick 执行材料供应",
                                newTasks.size());
                        for (SimuKraftCompat.ActiveBuildTask task : newTasks) {
                            if (task.position() != null) {
                                suppliedBuildPositions.add(task.position());
                            }
                        }
                        // 缓存待执行的供应任务，延迟到下一 tick 执行（避免检测+供应在同一 tick）
                        pendingSupplyTasks = newTasks;
                        pendingSupplyShopData = shopData;
                        supplyExecuteAtTick = currentTick + 1; // 至少等待 1 tick
                    }

                    if (!hasActiveBuildTasks && hadTasks) {
                        SimUKraftExtra.LOGGER.info("[Schedule] 所有建造任务已完成");
                        cachedBuildTasks = null;
                    }
                } catch (Exception e) {
                    SimUKraftExtra.LOGGER.warn("[Schedule] 任务检测异常: {}", e.getMessage());
                }
            }
        }
    }
}
