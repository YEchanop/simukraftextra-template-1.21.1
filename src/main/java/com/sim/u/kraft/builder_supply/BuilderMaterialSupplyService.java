package com.sim.u.kraft.builder_supply;

import com.sim.u.kraft.shop.ShopConfig;
import com.sim.u.kraft.shop.ShopItem;
import com.sim.u.kraft.shop.ShopService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.*;

public final class BuilderMaterialSupplyService {

    private static final int DEFAULT_SEARCH_RADIUS = 3;

    private BuilderMaterialSupplyService() {
    }

    public static class SupplyResult {
        private final boolean success;
        private final int providedFromChest;
        private final int providedFromShop;
        private final double totalCost;
        private final String errorMessage;

        public SupplyResult(boolean success, int providedFromChest, int providedFromShop, double totalCost, String errorMessage) {
            this.success = success;
            this.providedFromChest = providedFromChest;
            this.providedFromShop = providedFromShop;
            this.totalCost = totalCost;
            this.errorMessage = errorMessage;
        }

        public boolean success() { return success; }
        public int providedFromChest() { return providedFromChest; }
        public int providedFromShop() { return providedFromShop; }
        public double totalCost() { return totalCost; }
        public String errorMessage() { return errorMessage; }
    }

    public static SupplyResult supplyMaterial(ServerLevel level, BlockPos buildBoxPos, Item item, int quantity,
                                               @Nullable ServerPlayer actor, String shopName) {
        return supplyMaterial(level, buildBoxPos, item, quantity, actor, shopName, DEFAULT_SEARCH_RADIUS);
    }

    public static SupplyResult supplyMaterial(ServerLevel level, BlockPos buildBoxPos, Item item, int quantity,
                                               @Nullable ServerPlayer actor, String shopName, int searchRadius) {
        if (level == null || buildBoxPos == null || item == null || quantity <= 0) {
            return new SupplyResult(false, 0, 0, 0, "无效的参数");
        }

        int remaining = quantity;
        int providedFromChest = 0;
        int providedFromShop = 0;
        double totalCost = 0;

        int fromChest = takeFromNearbyChests(level, buildBoxPos, item, remaining, searchRadius);
        providedFromChest = fromChest;
        remaining -= fromChest;

        if (remaining > 0) {
            ShopService.BuyResult result = buyFromShop(level, item, remaining, actor, shopName);
            if (result.success()) {
                providedFromShop = remaining;
                totalCost = result.totalCost();
                remaining = 0;
            } else {
                return new SupplyResult(false, providedFromChest, 0, 0,
                        "商店购买失败: " + result.errorMessage() + " (箱子提供了 " + providedFromChest + " 个，还缺 " + remaining + " 个)");
            }
        }

        return new SupplyResult(true, providedFromChest, providedFromShop, totalCost, null);
    }

    private static int takeFromNearbyChests(ServerLevel level, BlockPos center, Item item, int quantity, int radius) {
        int taken = 0;
        int remaining = quantity;

        List<Container> nearbyContainers = findNearbyContainers(level, center, radius);
        for (Container container : nearbyContainers) {
            if (remaining <= 0) break;

            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                if (remaining <= 0) break;

                ItemStack stack = container.getItem(slot);
                if (!stack.isEmpty() && stack.getItem() == item) {
                    int canTake = Math.min(stack.getCount(), remaining);
                    ItemStack takenStack = container.removeItem(slot, canTake);
                    taken += takenStack.getCount();
                    remaining -= takenStack.getCount();
                }
            }
        }

        return taken;
    }

    private static List<Container> findNearbyContainers(ServerLevel level, BlockPos center, int radius) {
        List<Container> containers = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof Container container) {
                containers.add(container);
            }
        }
        return containers;
    }

    private static ShopService.BuyResult buyFromShop(ServerLevel level, Item item, int quantity,
                                                       @Nullable ServerPlayer actor, String shopName) {
        if (actor == null) {
            return new ShopService.BuyResult(false, "没有可用于购买的玩家", 0);
        }

        List<ShopItem> shopItems = ShopConfig.loadShop(shopName != null ? shopName : "default");
        String itemKey = BuiltInRegistries.ITEM.getKey(item).toString();

        for (ShopItem shopItem : shopItems) {
            if (shopItem.itemKey().equals(itemKey) && shopItem.buyPrice() > 0) {
                return ShopService.buyItem(actor, shopItem, quantity);
            }
        }

        return new ShopService.BuyResult(false, "商店中没有该物品: " + itemKey, 0);
    }

    public static Map<Item, Integer> scanChestMaterials(ServerLevel level, BlockPos center, int radius) {
        Map<Item, Integer> materials = new HashMap<>();
        List<Container> containers = findNearbyContainers(level, center, radius);
        for (Container container : containers) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                ItemStack stack = container.getItem(slot);
                if (!stack.isEmpty()) {
                    materials.merge(stack.getItem(), stack.getCount(), Integer::sum);
                }
            }
        }
        return materials;
    }
}
