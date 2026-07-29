package com.sim.u.kraft.shop;

import com.sim.u.kraft.feeding.SimuKraftCompat;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ShopService {
    public static class BuyResult {
        private final boolean success;
        private final String errorMessage;
        private final double totalCost;

        public BuyResult(boolean success, String errorMessage, double totalCost) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.totalCost = totalCost;
        }

        public boolean success() { return success; }
        public String errorMessage() { return errorMessage; }
        public double totalCost() { return totalCost; }
    }

    public static class SellResult {
        private final boolean success;
        private final String errorMessage;
        private final double totalEarned;

        public SellResult(boolean success, String errorMessage, double totalEarned) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.totalEarned = totalEarned;
        }

        public boolean success() { return success; }
        public String errorMessage() { return errorMessage; }
        public double totalEarned() { return totalEarned; }
    }

    public static BuyResult buyItem(ServerPlayer player, ShopItem shopItem, int quantity) {
        if (quantity <= 0) {
            return new BuyResult(false, "购买数量必须大于0", 0);
        }

        if (!shopItem.unlimitedBuy() && quantity > shopItem.maxBuyQuantity()) {
            return new BuyResult(false, "单次购买不能超过 " + shopItem.maxBuyQuantity() + " 个", 0);
        }

        double totalPrice = shopItem.buyPriceForQuantity(quantity);
        if (shopItem.buyPrice() <= 0) {
            return new BuyResult(false, "该物品不支持购买", 0);
        }

        if (totalPrice <= 0) {
            return new BuyResult(false, "无效的价格", 0);
        }

        if (!checkBuyPermission(player, shopItem)) {
            return new BuyResult(false, "您没有购买此物品的权限", 0);
        }

        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(player.serverLevel(), player.getUUID());
        if (cityOpt.isEmpty()) {
            return new BuyResult(false, "您未加入任何城市", 0);
        }

        SimuKraftCompat.CityInfo city = cityOpt.get();
        double balance = SimuKraftCompat.getCityBalance(player.serverLevel(), city.cityId());

        if (balance < totalPrice) {
            return new BuyResult(false, "您的城市资金不足", 0);
        }

        boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(player.serverLevel(), city.cityId(), player, totalPrice, "购买商店物品");
        if (!withdrawSuccess) {
            return new BuyResult(false, "扣款失败", 0);
        }

        ItemStack itemStack = shopItem.createStack(quantity);
        player.getInventory().add(itemStack);

        if (!itemStack.isEmpty()) {
            player.drop(itemStack, false);
        }

        SimUKraftExtra.LOGGER.info("商店购买: {} ({}) 购买 {} x {} @ {} 金币",
                player.getName().getString(), city.cityName(), quantity, shopItem.getItemName(), totalPrice);

        return new BuyResult(true, null, totalPrice);
    }

    public static BuyResult buyItemForCity(ServerLevel level, UUID cityId, String cityName, ShopItem shopItem, int quantity) {
        if (quantity <= 0) {
            return new BuyResult(false, "购买数量必须大于0", 0);
        }

        // 市民自动购买不限制单次购买数量，确保材料买齐

        double totalPrice = shopItem.buyPriceForQuantity(quantity);
        if (shopItem.buyPrice() <= 0 || totalPrice <= 0) {
            return new BuyResult(false, "该物品不支持购买或价格无效", 0);
        }

        double balance = SimuKraftCompat.getCityBalance(level, cityId);
        if (balance < totalPrice) {
            return new BuyResult(false, "城市资金不足", 0);
        }

        boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, cityId, null, totalPrice, "自动购买建造材料");
        if (!withdrawSuccess) {
            return new BuyResult(false, "扣款失败", 0);
        }

        SimUKraftExtra.LOGGER.info("自动购买建造材料: ({}) 购买 {} x {} @ {} 金币",
                cityName != null ? cityName : cityId, quantity, shopItem.getItemName(), totalPrice);

        return new BuyResult(true, null, totalPrice);
    }

    private static boolean checkBuyPermission(ServerPlayer player, ShopItem shopItem) {
        ShopItem.BuyPermission permission = shopItem.buyPermission();
        // CITIZEN_ONLY: 只有市民（NPC）能购买，玩家不能买
        if (permission == ShopItem.BuyPermission.CITIZEN_ONLY) {
            return false;
        }
        // PLAYER_ONLY: 只有玩家能购买
        if (permission == ShopItem.BuyPermission.PLAYER_ONLY) {
            return true;
        }
        // BOTH: 都能买
        return true;
    }

    public static SellResult sellItem(ServerPlayer player, ShopItem shopItem, int quantity) {
        if (quantity <= 0) {
            return new SellResult(false, "出售数量必须大于0", 0);
        }

        if (!shopItem.unlimitedSell() && quantity > shopItem.maxSellQuantity()) {
            return new SellResult(false, "单次出售不能超过 " + shopItem.maxSellQuantity() + " 个", 0);
        }

        double totalPrice = shopItem.sellPriceForQuantity(quantity);
        if (shopItem.sellPrice() <= 0) {
            return new SellResult(false, "该物品不支持出售", 0);
        }

        if (totalPrice <= 0) {
            return new SellResult(false, "无效的价格", 0);
        }

        Inventory inventory = player.getInventory();
        int available = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(shopItem.getItem())) {
                available += stack.getCount();
            }
        }

        if (available < quantity) {
            return new SellResult(false, "背包中物品不足", 0);
        }

        int remaining = quantity;
        for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(shopItem.getItem())) {
                int take = Math.min(stack.getCount(), remaining);
                stack.shrink(take);
                remaining -= take;
            }
        }

        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(player.serverLevel(), player.getUUID());
        if (cityOpt.isEmpty()) {
            return new SellResult(false, "您未加入任何城市", 0);
        }

        SimuKraftCompat.CityInfo city = cityOpt.get();

        boolean depositSuccess = SimuKraftCompat.depositCityFunds(player.serverLevel(), city.cityId(), player, totalPrice, "出售商店物品");
        if (!depositSuccess) {
            return new SellResult(false, "收款失败", 0);
        }

        SimUKraftExtra.LOGGER.info("商店出售: {} ({}) 出售 {} x {} @ {} 金币",
                player.getName().getString(), city.cityName(), quantity, shopItem.getItemName(), totalPrice);

        return new SellResult(true, null, totalPrice);
    }

    public static List<ShopItem> getShopItems(String shopName) {
        return ShopConfig.loadShop(shopName);
    }

    public static List<String> getShopNames() {
        return ShopConfig.getShopNames();
    }

    public static boolean createShop(String shopName, List<ShopItem> items) {
        return ShopConfig.saveShop(shopName, items);
    }

    public static boolean deleteShop(String shopName) {
        return ShopConfig.deleteShop(shopName);
    }

    public static boolean addItemToShop(String shopName, ShopItem item) {
        List<ShopItem> items = ShopConfig.loadShop(shopName);
        items.add(item);
        return ShopConfig.saveShop(shopName, items);
    }

    public static boolean removeItemFromShop(String shopName, String itemKey) {
        List<ShopItem> items = ShopConfig.loadShop(shopName);
        items.removeIf(item -> item.itemKey().equals(itemKey));
        return ShopConfig.saveShop(shopName, items);
    }

    public static boolean updateItemInShop(String shopName, String itemKey, double buyPrice, double sellPrice, double buyPricePerStack, double sellPricePerStack, int maxBuyQuantity, int maxSellQuantity, boolean unlimitedBuy, boolean unlimitedSell) {
        List<ShopItem> items = ShopConfig.loadShop(shopName);
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).itemKey().equals(itemKey)) {
                ShopItem existing = items.get(i);
                items.set(i, new ShopItem(itemKey, buyPrice, sellPrice, buyPricePerStack, sellPricePerStack, maxBuyQuantity, maxSellQuantity, unlimitedBuy, unlimitedSell, existing.buyPermission()));
                return ShopConfig.saveShop(shopName, items);
            }
        }
        return false;
    }

    public static void init() {
        ShopConfig.createDefaultShop();
    }
}