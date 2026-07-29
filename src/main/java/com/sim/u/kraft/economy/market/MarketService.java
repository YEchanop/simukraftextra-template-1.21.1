package com.sim.u.kraft.economy.market;

import com.sim.u.kraft.feeding.SimuKraftCompat;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;

import java.util.*;
import java.util.stream.Collectors;

public class MarketService {
    private static final Object lock = new Object();

    private static Map<UUID, MarketItem> getListingsMap(ServerLevel level) {
        return MarketSavedData.get(level).getListings();
    }

    public static List<MarketItem> getAllListings(ServerLevel level) {
        return new ArrayList<>(getListingsMap(level).values());
    }

    public static List<MarketItem> getListingsBySeller(ServerLevel level, UUID cityId) {
        return getListingsMap(level).values().stream()
                .filter(item -> item.sellerCityId().equals(cityId))
                .collect(Collectors.toList());
    }

    public static MarketItem getListing(ServerLevel level, UUID listingId) {
        return getListingsMap(level).get(listingId);
    }

    public static class SellResult {
        private final boolean success;
        private final String errorMessage;
        private final UUID listingId;

        public SellResult(boolean success, String errorMessage, UUID listingId) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.listingId = listingId;
        }

        public boolean success() { return success; }
        public String errorMessage() { return errorMessage; }
        public UUID listingId() { return listingId; }
    }

    public static SellResult createListing(ServerPlayer player, Item item, int quantity, double pricePerUnit) {
        ServerLevel level = player.serverLevel();

        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return new SellResult(false, "您未加入任何城市", null);
        }

        SimuKraftCompat.CityInfo city = cityOpt.get();

        if (quantity <= 0) {
            return new SellResult(false, "数量必须大于0", null);
        }

        if (pricePerUnit <= 0) {
            return new SellResult(false, "单价必须大于0", null);
        }

        if (MarketBlacklistConfig.getInstance().isItemRestricted(item)) {
            return new SellResult(false, "该物品禁止交易", null);
        }

        Inventory inventory = player.getInventory();
        int available = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                available += stack.getCount();
            }
        }

        if (available < quantity) {
            return new SellResult(false, "背包中物品不足", null);
        }

        int remaining = quantity;
        ItemStack firstStack = null;
        for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                if (firstStack == null) {
                    firstStack = stack.copy();
                }
                int take = Math.min(stack.getCount(), remaining);
                stack.shrink(take);
                remaining -= take;
            }
        }

        UUID listingId = UUID.randomUUID();
        MarketItem marketItem = new MarketItem(listingId, city.cityId(), city.cityName(), player.getUUID(), firstStack != null ? firstStack : new ItemStack(item, quantity), quantity, quantity, pricePerUnit, System.currentTimeMillis(), false, false, 0L, 0.0, 0.0, null, null, null);

        synchronized (lock) {
            getListingsMap(level).put(listingId, marketItem);
            MarketSavedData.get(level).setDirty();
        }

        SimUKraftExtra.LOGGER.info("市场上架: {} ({}) 上架 {} x {} @ {} 金币",
            player.getName().getString(), city.cityName(), quantity, item.getDescriptionId(), pricePerUnit);

        return new SellResult(true, null, listingId);
    }

    public static SellResult createAuction(ServerPlayer player, Item item, int quantity, double startPrice, double minBidIncrement, long endTime) {
        ServerLevel level = player.serverLevel();

        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return new SellResult(false, "您未加入任何城市", null);
        }

        SimuKraftCompat.CityInfo city = cityOpt.get();

        if (quantity <= 0) {
            return new SellResult(false, "数量必须大于0", null);
        }

        if (startPrice <= 0) {
            return new SellResult(false, "起拍价必须大于0", null);
        }

        if (minBidIncrement < 0) {
            return new SellResult(false, "最低加价幅度不能为负数", null);
        }

        if (endTime <= System.currentTimeMillis()) {
            return new SellResult(false, "结束时间必须晚于当前时间", null);
        }

        if (MarketBlacklistConfig.getInstance().isItemRestricted(item)) {
            return new SellResult(false, "该物品禁止交易", null);
        }

        Inventory inventory = player.getInventory();
        int available = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                available += stack.getCount();
            }
        }

        if (available < quantity) {
            return new SellResult(false, "背包中物品不足", null);
        }

        int remaining = quantity;
        ItemStack firstStack = null;
        for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                if (firstStack == null) {
                    firstStack = stack.copy();
                }
                int take = Math.min(stack.getCount(), remaining);
                stack.shrink(take);
                remaining -= take;
            }
        }

        UUID listingId = UUID.randomUUID();
        ItemStack itemStack = firstStack != null ? firstStack : new ItemStack(item, quantity);
        MarketItem marketItem = new MarketItem(listingId, city.cityId(), city.cityName(), player.getUUID(), itemStack, quantity, quantity, startPrice, System.currentTimeMillis(), false, true, endTime, minBidIncrement, startPrice, null, null, null);

        synchronized (lock) {
            getListingsMap(level).put(listingId, marketItem);
            MarketSavedData.get(level).setDirty();
        }

        SimUKraftExtra.LOGGER.info("拍卖上架: {} ({}) 拍卖 {} x {} 起拍价 {} 金币 加价幅度 {} 结束时间 {}",
            player.getName().getString(), city.cityName(), quantity, item.getDescriptionId(), startPrice, minBidIncrement, endTime);

        return new SellResult(true, null, listingId);
    }

    public static class BuyResult {
        private final boolean success;
        private final String errorMessage;

        public BuyResult(boolean success, String errorMessage) {
            this.success = success;
            this.errorMessage = errorMessage;
        }

        public boolean success() { return success; }
        public String errorMessage() { return errorMessage; }
    }

    public static class BidResult {
        private final boolean success;
        private final String errorMessage;

        public BidResult(boolean success, String errorMessage) {
            this.success = success;
            this.errorMessage = errorMessage;
        }

        public boolean success() { return success; }
        public String errorMessage() { return errorMessage; }
    }

    public static BuyResult buyItem(ServerPlayer player, UUID listingId, int quantity) {
        ServerLevel level = player.serverLevel();

        synchronized (lock) {
            MarketItem marketItem = getListingsMap(level).get(listingId);
            if (marketItem == null) {
                return new BuyResult(false, "商品不存在或已下架");
            }

            SimUKraftExtra.LOGGER.info("购买商品: listingId={}, isBuyOrder={}, creatorPlayerId={}, item={}, quantity={}",
                listingId, marketItem.isBuyOrder(), marketItem.creatorPlayerId(), marketItem.item().getDescriptionId(), quantity);

            if (quantity <= 0) {
                return new BuyResult(false, "购买数量必须大于0");
            }

            if (quantity > marketItem.remainingQuantity()) {
                return new BuyResult(false, "购买数量超过剩余库存");
            }

            if (marketItem.creatorPlayerId() != null && marketItem.creatorPlayerId().equals(player.getUUID())) {
                return new BuyResult(false, "不能购买自己上架的物品");
            }

            Optional<SimuKraftCompat.CityInfo> sellerCityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
            if (sellerCityOpt.isEmpty()) {
                return new BuyResult(false, "您未加入任何城市");
            }

            SimuKraftCompat.CityInfo sellerCity = sellerCityOpt.get();

            double totalPrice = marketItem.priceForQuantity(quantity);

            if (marketItem.isBuyOrder()) {
                int available = 0;
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (!stack.isEmpty() && stack.is(marketItem.item())) {
                        available += stack.getCount();
                    }
                }
                if (available < quantity) {
                    return new BuyResult(false, "背包中物品不足");
                }

                int remaining = quantity;
                for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (!stack.isEmpty() && stack.is(marketItem.item())) {
                        int take = Math.min(stack.getCount(), remaining);
                        stack.shrink(take);
                        remaining -= take;
                    }
                }

                boolean depositSuccess = SimuKraftCompat.depositCityFunds(level, sellerCity.cityId(), player, totalPrice, "出售商品收入");
                if (!depositSuccess) {
                    return new BuyResult(false, "收款失败");
                }

                if (marketItem.creatorPlayerId() != null) {
                    ServerPlayer buyerPlayer = level.getServer().getPlayerList().getPlayer(marketItem.creatorPlayerId());
                    SimUKraftExtra.LOGGER.info("收购订单交易: 创建者UUID={}, 找到玩家={}", marketItem.creatorPlayerId(), buyerPlayer != null ? buyerPlayer.getName().getString() : "null");
                    if (buyerPlayer != null) {
                        ItemStack itemStack = marketItem.createStack(quantity);
                        buyerPlayer.getInventory().add(itemStack);
                        SimUKraftExtra.LOGGER.info("收购订单交易: 尝试添加物品 {} x {} 到玩家 {} 背包, 剩余={}", 
                            marketItem.item().getDescriptionId(), quantity, buyerPlayer.getName().getString(), itemStack.getCount());
                        if (!itemStack.isEmpty()) {
                            buyerPlayer.drop(itemStack, false);
                            SimUKraftExtra.LOGGER.info("收购订单交易: 背包已满，物品掉落到玩家位置");
                        }
                    } else {
                        MarketSavedData data = MarketSavedData.get(level);
                        data.addPendingDelivery(marketItem.creatorPlayerId(), marketItem.item(), quantity);
                        data.setDirty();
                        SimUKraftExtra.LOGGER.info("收购订单交易: 玩家不在线，加入待领取列表");
                    }
                }

                SimUKraftExtra.LOGGER.info("市场交易: {} ({}) 卖给收购订单 {} x {} @ {} 金币 <- {}", 
                    player.getName().getString(), sellerCity.cityName(), quantity, marketItem.item().getDescriptionId(), 
                    totalPrice, marketItem.sellerCityName());
            } else {
                double buyerBalance = SimuKraftCompat.getCityBalance(level, sellerCity.cityId());

                if (buyerBalance < totalPrice) {
                    return new BuyResult(false, "您的城市资金不足");
                }

                boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, sellerCity.cityId(), player, totalPrice, "购买商品");
                if (!withdrawSuccess) {
                    return new BuyResult(false, "扣款失败");
                }

                boolean depositSuccess = SimuKraftCompat.depositCityFunds(level, marketItem.sellerCityId(), player, totalPrice, "出售商品收入");
                if (!depositSuccess) {
                    SimuKraftCompat.depositCityFunds(level, sellerCity.cityId(), player, totalPrice, "交易失败回滚");
                    return new BuyResult(false, "卖家收款失败，已回滚");
                }

                ItemStack itemStack = marketItem.createStack(quantity);
                player.getInventory().add(itemStack);

                SimUKraftExtra.LOGGER.info("市场交易: {} ({}) 购买 {} x {} @ {} 金币 -> {}", 
                    player.getName().getString(), sellerCity.cityName(), quantity, marketItem.item().getDescriptionId(), 
                    totalPrice, marketItem.sellerCityName());
            }

            if (quantity == marketItem.remainingQuantity()) {
                getListingsMap(level).remove(listingId);
            } else {
                getListingsMap(level).put(listingId, marketItem.withRemainingQuantity(marketItem.remainingQuantity() - quantity));
            }
            MarketSavedData.get(level).setDirty();

            return new BuyResult(true, null);
        }
    }

    public static BidResult placeBid(ServerPlayer player, UUID listingId, double bidAmount) {
        ServerLevel level = player.serverLevel();

        synchronized (lock) {
            MarketItem marketItem = getListingsMap(level).get(listingId);
            if (marketItem == null) {
                return new BidResult(false, "拍卖不存在或已下架");
            }

            if (!marketItem.isAuction()) {
                return new BidResult(false, "该挂单不是拍卖");
            }

            if (marketItem.endTime() <= System.currentTimeMillis()) {
                return new BidResult(false, "拍卖已结束");
            }

            if (marketItem.creatorPlayerId() != null && marketItem.creatorPlayerId().equals(player.getUUID())) {
                return new BidResult(false, "不能对自己的拍卖出价");
            }

            if (marketItem.highestBidderId() != null && marketItem.highestBidderId().equals(player.getUUID())) {
                return new BidResult(false, "您已经是当前最高出价者");
            }

            if (bidAmount < marketItem.currentHighestBid() + marketItem.minBidIncrement()) {
                return new BidResult(false, "出价金额必须大于等于 " + (marketItem.currentHighestBid() + marketItem.minBidIncrement()));
            }

            UUID previousBidderId = marketItem.highestBidderId();

            MarketItem updated = marketItem.withNewBid(player.getUUID(), bidAmount, System.currentTimeMillis());

            getListingsMap(level).put(listingId, updated);
            MarketSavedData.get(level).setDirty();

            if (previousBidderId != null) {
                ServerPlayer previousBidder = level.getServer().getPlayerList().getPlayer(previousBidderId);
                if (previousBidder != null) {
                    previousBidder.sendSystemMessage(Component.literal("您的出价已被超出，当前最高出价为 " + bidAmount + " 金币"));
                }
            }

            SimUKraftExtra.LOGGER.info("拍卖出价: {} 对拍卖 {} 出价 {} 金币",
                player.getName().getString(), listingId, bidAmount);

            return new BidResult(true, null);
        }
    }

    public static class DelistResult {
        private final boolean success;
        private final String errorMessage;

        public DelistResult(boolean success, String errorMessage) {
            this.success = success;
            this.errorMessage = errorMessage;
        }

        public boolean success() { return success; }
        public String errorMessage() { return errorMessage; }
    }

    public static DelistResult delistItem(ServerPlayer player, UUID listingId) {
        ServerLevel level = player.serverLevel();

        synchronized (lock) {
            MarketItem marketItem = getListingsMap(level).get(listingId);
            if (marketItem == null) {
                return new DelistResult(false, "商品不存在");
            }

            Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
            if (cityOpt.isEmpty()) {
                return new DelistResult(false, "您未加入任何城市");
            }

            SimuKraftCompat.CityInfo city = cityOpt.get();
            if (!city.cityId().equals(marketItem.sellerCityId())) {
                return new DelistResult(false, "您不是该商品的卖家");
            }

            if (marketItem.isAuction() && marketItem.highestBidderId() != null) {
                return new DelistResult(false, "拍卖已有出价，无法下架");
            }

            if (marketItem.isBuyOrder()) {
                double totalPrice = marketItem.totalPrice();
                SimuKraftCompat.depositCityFunds(level, city.cityId(), player, totalPrice, "取消收购订单退款");
            } else {
                ItemStack itemStack = marketItem.createStack(marketItem.remainingQuantity());
                player.getInventory().add(itemStack);
            }

            getListingsMap(level).remove(listingId);
            MarketSavedData.get(level).setDirty();

            SimUKraftExtra.LOGGER.info("市场下架: {} ({}) 下架 {} x {}", 
                player.getName().getString(), city.cityName(), marketItem.remainingQuantity(), 
                marketItem.item().getDescriptionId());

            return new DelistResult(true, null);
        }
    }

    public static class RestockResult {
        private final boolean success;
        private final String errorMessage;

        public RestockResult(boolean success, String errorMessage) {
            this.success = success;
            this.errorMessage = errorMessage;
        }

        public boolean success() { return success; }
        public String errorMessage() { return errorMessage; }
    }

    public static class MessageResult {
        private final boolean success;
        private final String message;
        private final List<MarketItem.Message> messages;

        public MessageResult(boolean success, String message, List<MarketItem.Message> messages) {
            this.success = success;
            this.message = message;
            this.messages = messages;
        }

        public boolean success() { return success; }
        public String message() { return message; }
        public List<MarketItem.Message> messages() { return messages; }
    }

    public static MessageResult addMessage(ServerPlayer player, UUID listingId, String content, UUID replyTo) {
        ServerLevel level = player.serverLevel();

        synchronized (lock) {
            MarketItem marketItem = getListingsMap(level).get(listingId);
            if (marketItem == null) {
                return new MessageResult(false, "商品不存在", null);
            }

            if (content == null || content.trim().isEmpty()) {
                return new MessageResult(false, "留言内容不能为空", null);
            }

            MarketItem.Message newMessage = new MarketItem.Message(
                    UUID.randomUUID(),
                    player.getUUID(),
                    player.getName().getString(),
                    content.trim(),
                    System.currentTimeMillis(),
                    replyTo
            );

            MarketItem updatedItem = marketItem.withNewMessage(newMessage);
            getListingsMap(level).put(listingId, updatedItem);
            MarketSavedData.get(level).setDirty();

            if (marketItem.creatorPlayerId() != null && !marketItem.creatorPlayerId().equals(player.getUUID())) {
                for (ServerPlayer onlinePlayer : level.getServer().getPlayerList().getPlayers()) {
                    if (onlinePlayer.getUUID().equals(marketItem.creatorPlayerId())) {
                        onlinePlayer.sendSystemMessage(Component.literal("[市场] 您的商品有新留言"));
                        break;
                    }
                }
            }

            SimUKraftExtra.LOGGER.info("市场留言: {} 在商品 {} 留言: {}", 
                player.getName().getString(), listingId, content.trim());

            return new MessageResult(true, "留言成功", updatedItem.messages());
        }
    }

    public static class BuyOrderResult {
        private final boolean success;
        private final String errorMessage;
        private final UUID listingId;

        public BuyOrderResult(boolean success, String errorMessage, UUID listingId) {
            this.success = success;
            this.errorMessage = errorMessage;
            this.listingId = listingId;
        }

        public boolean success() { return success; }
        public String errorMessage() { return errorMessage; }
        public UUID listingId() { return listingId; }
    }

    public static BuyOrderResult createBuyOrder(ServerPlayer player, Item item, int quantity, double pricePerUnit) {
        ServerLevel level = player.serverLevel();

        Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
        if (cityOpt.isEmpty()) {
            return new BuyOrderResult(false, "您未加入任何城市", null);
        }

        SimuKraftCompat.CityInfo city = cityOpt.get();

        if (quantity <= 0) {
            return new BuyOrderResult(false, "数量必须大于0", null);
        }

        if (pricePerUnit <= 0) {
            return new BuyOrderResult(false, "单价必须大于0", null);
        }

        if (MarketBlacklistConfig.getInstance().isItemRestricted(item)) {
            return new BuyOrderResult(false, "该物品禁止交易", null);
        }

        double totalPrice = pricePerUnit * quantity;
        double cityBalance = SimuKraftCompat.getCityBalance(level, city.cityId());

        if (cityBalance < totalPrice) {
            return new BuyOrderResult(false, "您的城市资金不足", null);
        }

        synchronized (lock) {
            boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, city.cityId(), player, totalPrice, "创建收购订单");
            if (!withdrawSuccess) {
                return new BuyOrderResult(false, "扣款失败", null);
            }

            UUID listingId = UUID.randomUUID();
            MarketItem marketItem = new MarketItem(listingId, city.cityId(), city.cityName(), player.getUUID(), item, quantity, quantity, pricePerUnit, System.currentTimeMillis(), true);

            getListingsMap(level).put(listingId, marketItem);
            MarketSavedData.get(level).setDirty();

            SimUKraftExtra.LOGGER.info("市场收购: {} ({}) 收购 {} x {} @ {} 金币", 
                player.getName().getString(), city.cityName(), quantity, item.getDescriptionId(), pricePerUnit);

            return new BuyOrderResult(true, null, listingId);
        }
    }

    public static RestockResult restockItem(ServerPlayer player, UUID listingId, int quantity) {
        ServerLevel level = player.serverLevel();

        synchronized (lock) {
            MarketItem marketItem = getListingsMap(level).get(listingId);
            if (marketItem == null) {
                return new RestockResult(false, "商品不存在");
            }

            Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, player.getUUID());
            if (cityOpt.isEmpty()) {
                return new RestockResult(false, "您未加入任何城市");
            }

            SimuKraftCompat.CityInfo city = cityOpt.get();
            if (!city.cityId().equals(marketItem.sellerCityId())) {
                return new RestockResult(false, "您不是该商品的卖家");
            }

            if (quantity <= 0) {
                return new RestockResult(false, "补货数量必须大于0");
            }

            Inventory inventory = player.getInventory();
            int available = 0;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.isEmpty() && stack.is(marketItem.item())) {
                    available += stack.getCount();
                }
            }

            if (available < quantity) {
                return new RestockResult(false, "背包中物品不足");
            }

            int remaining = quantity;
            for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.isEmpty() && stack.is(marketItem.item())) {
                    int take = Math.min(stack.getCount(), remaining);
                    stack.shrink(take);
                    remaining -= take;
                }
            }

            int newRemaining = marketItem.remainingQuantity() + quantity;
            MarketItem updatedItem = new MarketItem(
                listingId,
                marketItem.sellerCityId(),
                marketItem.sellerCityName(),
                marketItem.creatorPlayerId(),
                marketItem.itemStack(),
                marketItem.quantity(),
                newRemaining,
                marketItem.pricePerUnit(),
                marketItem.createdAt(),
                marketItem.isBuyOrder()
            );
            getListingsMap(level).put(listingId, updatedItem);
            MarketSavedData.get(level).setDirty();

            SimUKraftExtra.LOGGER.info("市场补货: {} ({}) 补货 {} x {}", 
                player.getName().getString(), city.cityName(), quantity, marketItem.item().getDescriptionId());

            return new RestockResult(true, null);
        }
    }

    public static List<MarketItem> searchItems(ServerLevel level, String query) {
        if (query == null || query.isEmpty()) {
            return getListingsMap(level).values().stream()
                    .filter(item -> !item.isAuction())
                    .collect(Collectors.toList());
        }
        String lowerQuery = query.toLowerCase();
        return getListingsMap(level).values().stream()
                .filter(item -> !item.isAuction())
                .filter(item -> {
                    String itemName = item.getItemName().toLowerCase();
                    String itemKey = item.getItemKey().toLowerCase();
                    return itemName.contains(lowerQuery) || itemKey.contains(lowerQuery);
                })
                .collect(Collectors.toList());
    }

    public static int getTotalListings(ServerLevel level) {
        return getListingsMap(level).size();
    }

    public static double getMarketVolume(ServerLevel level) {
        return getListingsMap(level).values().stream()
                .mapToDouble(MarketItem::totalPrice)
                .sum();
    }

    public static void checkExpiredAuctions(ServerLevel level) {
        long now = System.currentTimeMillis();
        List<UUID> toRemove = new ArrayList<>();

        synchronized (lock) {
            Map<UUID, MarketItem> listings = getListingsMap(level);

            for (Map.Entry<UUID, MarketItem> entry : listings.entrySet()) {
                UUID listingId = entry.getKey();
                MarketItem item = entry.getValue();

                if (!item.isAuction() || item.endTime() > now) continue;

                UUID winningBidderId = null;
                double winningAmount = 0;
                UUID buyerCityId = null;

                if (item.highestBidderId() != null) {
                    Set<UUID> checkedBidders = new HashSet<>();
                    checkedBidders.add(item.highestBidderId());

                    Optional<SimuKraftCompat.CityInfo> bidderCityOpt = SimuKraftCompat.findPlayerCity(level, item.highestBidderId());
                    if (bidderCityOpt.isPresent() && SimuKraftCompat.getCityBalance(level, bidderCityOpt.get().cityId()) >= item.currentHighestBid()) {
                        winningBidderId = item.highestBidderId();
                        winningAmount = item.currentHighestBid();
                        buyerCityId = bidderCityOpt.get().cityId();
                    } else {
                        List<MarketItem.Bid> bids = item.bidHistory();
                        for (int i = bids.size() - 1; i >= 0; i--) {
                            MarketItem.Bid bid = bids.get(i);
                            if (checkedBidders.contains(bid.bidderId())) continue;
                            checkedBidders.add(bid.bidderId());
                            Optional<SimuKraftCompat.CityInfo> cityOpt = SimuKraftCompat.findPlayerCity(level, bid.bidderId());
                            if (cityOpt.isPresent() && SimuKraftCompat.getCityBalance(level, cityOpt.get().cityId()) >= bid.amount()) {
                                winningBidderId = bid.bidderId();
                                winningAmount = bid.amount();
                                buyerCityId = cityOpt.get().cityId();
                                break;
                            }
                        }
                    }
                }

                ServerPlayer buyerPlayer = winningBidderId != null ? level.getServer().getPlayerList().getPlayer(winningBidderId) : null;
                ServerPlayer sellerPlayer = item.creatorPlayerId() != null ? level.getServer().getPlayerList().getPlayer(item.creatorPlayerId()) : null;
                ServerPlayer actor = buyerPlayer != null ? buyerPlayer : sellerPlayer;

                if (winningBidderId != null && actor == null) {
                    continue;
                }

                if (winningBidderId != null) {
                    boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, buyerCityId, actor, winningAmount, "拍卖中标付款");
                    if (!withdrawSuccess) {
                        refundItemsToSeller(level, item, sellerPlayer);
                        if (sellerPlayer != null) {
                            sellerPlayer.sendSystemMessage(Component.literal("您的拍卖品 " + item.getItemName() + " 因买家付款失败已流拍，物品已退回"));
                        }
                        toRemove.add(listingId);
                        continue;
                    }

                    boolean depositSuccess = SimuKraftCompat.depositCityFunds(level, item.sellerCityId(), actor, winningAmount, "拍卖售出收入");
                    if (!depositSuccess) {
                        SimuKraftCompat.depositCityFunds(level, buyerCityId, actor, winningAmount, "拍卖失败回滚");
                        refundItemsToSeller(level, item, sellerPlayer);
                        if (sellerPlayer != null) {
                            sellerPlayer.sendSystemMessage(Component.literal("您的拍卖品 " + item.getItemName() + " 因收款失败已流拍，物品已退回"));
                        }
                        toRemove.add(listingId);
                        continue;
                    }

                    if (buyerPlayer != null) {
                        ItemStack stack = item.createStack(item.remainingQuantity());
                        buyerPlayer.getInventory().add(stack);
                        if (!stack.isEmpty()) {
                            buyerPlayer.drop(stack, false);
                        }
                        buyerPlayer.sendSystemMessage(Component.literal("您以 " + winningAmount + " 金币赢得了拍卖: " + item.getItemName()));
                    } else {
                        MarketSavedData data = MarketSavedData.get(level);
                        data.addPendingDelivery(winningBidderId, item.item(), item.remainingQuantity());
                    }

                    if (sellerPlayer != null) {
                        sellerPlayer.sendSystemMessage(Component.literal("您的拍卖品 " + item.getItemName() + " 已以 " + winningAmount + " 金币售出"));
                    }

                    SimUKraftExtra.LOGGER.info("拍卖结算: listingId={}, 买家={}, 卖家城市={}, 成交价={}",
                        listingId, winningBidderId, item.sellerCityName(), winningAmount);
                } else {
                    refundItemsToSeller(level, item, sellerPlayer);

                    if (sellerPlayer != null) {
                        sellerPlayer.sendSystemMessage(Component.literal("您的拍卖品 " + item.getItemName() + " 已流拍，物品已退回"));
                    }

                    SimUKraftExtra.LOGGER.info("拍卖流拍: listingId={}, 物品退回卖家", listingId);
                }

                toRemove.add(listingId);
            }

            for (UUID id : toRemove) {
                listings.remove(id);
            }

            if (!toRemove.isEmpty()) {
                MarketSavedData.get(level).setDirty();
            }
        }
    }

    private static void refundItemsToSeller(ServerLevel level, MarketItem item, ServerPlayer sellerPlayer) {
        if (sellerPlayer != null) {
            ItemStack stack = item.createStack(item.remainingQuantity());
            sellerPlayer.getInventory().add(stack);
            if (!stack.isEmpty()) {
                sellerPlayer.drop(stack, false);
            }
        } else if (item.creatorPlayerId() != null) {
            MarketSavedData data = MarketSavedData.get(level);
            data.addPendingDelivery(item.creatorPlayerId(), item.item(), item.remainingQuantity());
        }
    }
}
