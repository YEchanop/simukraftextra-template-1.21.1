package com.sim.u.kraft.economy.market;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.HolderLookup;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class MarketSavedData extends SavedData {
    private static final String DATA_NAME = SimUKraftExtra.MODID + "_market_data";
    
    private final Map<UUID, MarketItem> listings = new ConcurrentHashMap<>();
    private final Map<UUID, List<PendingDelivery>> pendingDeliveries = new ConcurrentHashMap<>();
    private final Map<UUID, List<PendingMoney>> pendingMoneyDeliveries = new ConcurrentHashMap<>();

    public record PendingDelivery(Item item, int quantity) {}

    public record PendingMoney(double amount, String reason) {}

    public static MarketSavedData create() {
        return new MarketSavedData();
    }

    public static MarketSavedData load(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        MarketSavedData data = new MarketSavedData();
        try {
            if (tag.contains("listings", Tag.TAG_LIST)) {
                ListTag listingsTag = tag.getList("listings", Tag.TAG_COMPOUND);
                for (int i = 0; i < listingsTag.size(); i++) {
                    CompoundTag itemTag = listingsTag.getCompound(i);
                    try {
                        UUID listingId = UUID.fromString(itemTag.getString("listing_id"));
                        UUID sellerCityId = UUID.fromString(itemTag.getString("seller_city_id"));
                        String sellerCityName = itemTag.getString("seller_city_name");
                        int quantity = itemTag.getInt("quantity");
                        int remainingQuantity = itemTag.getInt("remaining_quantity");
                        double pricePerUnit = itemTag.getDouble("price_per_unit");
                        long createdAt = itemTag.getLong("created_at");
                        boolean buyOrder = itemTag.getBoolean("buy_order");
                        UUID creatorPlayerId = itemTag.contains("creator_player_id") ? UUID.fromString(itemTag.getString("creator_player_id")) : null;

                        ItemStack itemStack = ItemStack.EMPTY;
                        if (itemTag.contains("item_stack", Tag.TAG_COMPOUND)) {
                            itemStack = ItemStack.parse(lookupProvider, itemTag.getCompound("item_stack")).orElse(ItemStack.EMPTY);
                            if (!itemStack.isEmpty() && quantity > 0) {
                                itemStack.setCount(quantity);
                            }
                        }
                        if (itemStack.isEmpty()) {
                            String itemKey = itemTag.getString("item_key");
                            if (!itemKey.isEmpty()) {
                                String[] parts = itemKey.split(":");
                                ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(parts[0], parts.length > 1 ? parts[1] : "");
                                Item item = BuiltInRegistries.ITEM.get(loc);
                                itemStack = new ItemStack(item, Math.max(quantity, 1));
                            }
                        }

                        boolean isAuction = itemTag.getBoolean("is_auction");
                        long endTime = itemTag.getLong("end_time");
                        double minBidIncrement = itemTag.getDouble("min_bid_increment");
                        double currentHighestBid = itemTag.getDouble("current_highest_bid");
                        UUID highestBidderId = itemTag.contains("highest_bidder_id") ? UUID.fromString(itemTag.getString("highest_bidder_id")) : null;
                        List<MarketItem.Bid> bidHistory = new ArrayList<>();
                        if (itemTag.contains("bid_history", Tag.TAG_LIST)) {
                            ListTag bidHistoryTag = itemTag.getList("bid_history", Tag.TAG_COMPOUND);
                            for (int j = 0; j < bidHistoryTag.size(); j++) {
                                try {
                                    CompoundTag bidTag = bidHistoryTag.getCompound(j);
                                    bidHistory.add(MarketItem.Bid.fromTag(bidTag));
                                } catch (Exception ex) {
                                    SimUKraftExtra.LOGGER.warn("Failed to load bid entry: {}", ex.getMessage());
                                }
                            }
                        }

                        List<MarketItem.Message> messages = new ArrayList<>();
                        if (itemTag.contains("messages", Tag.TAG_LIST)) {
                            ListTag messagesTag = itemTag.getList("messages", Tag.TAG_COMPOUND);
                            for (int j = 0; j < messagesTag.size(); j++) {
                                try {
                                    CompoundTag msgTag = messagesTag.getCompound(j);
                                    messages.add(MarketItem.Message.fromTag(msgTag));
                                } catch (Exception ex) {
                                    SimUKraftExtra.LOGGER.warn("Failed to load message entry: {}", ex.getMessage());
                                }
                            }
                        }

                        MarketItem marketItem = new MarketItem(
                            listingId, sellerCityId, sellerCityName, creatorPlayerId, itemStack,
                            quantity, remainingQuantity, pricePerUnit, createdAt, buyOrder,
                            isAuction, endTime, minBidIncrement, currentHighestBid, highestBidderId, bidHistory, messages
                        );
                        data.listings.put(listingId, marketItem);
                    } catch (Exception e) {
                        SimUKraftExtra.LOGGER.warn("Failed to load market listing: {}", e.getMessage());
                    }
                }
            }
            if (tag.contains("pending_deliveries", Tag.TAG_LIST)) {
                ListTag deliveriesTag = tag.getList("pending_deliveries", Tag.TAG_LIST);
                for (int i = 0; i < deliveriesTag.size(); i++) {
                    CompoundTag deliveryTag = deliveriesTag.getCompound(i);
                    try {
                        UUID playerId = UUID.fromString(deliveryTag.getString("player_id"));
                        String itemKey = deliveryTag.getString("item_key");
                        int quantity = deliveryTag.getInt("quantity");
                        String[] parts = itemKey.split(":");
                        ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(parts[0], parts.length > 1 ? parts[1] : "");
                        Item item = BuiltInRegistries.ITEM.get(loc);
                        data.pendingDeliveries.computeIfAbsent(playerId, k -> new ArrayList<>())
                                .add(new PendingDelivery(item, quantity));
                    } catch (Exception e) {
                        SimUKraftExtra.LOGGER.warn("Failed to load pending delivery: {}", e.getMessage());
                    }
                }
            }
            if (tag.contains("pending_money_deliveries", Tag.TAG_LIST)) {
                ListTag moneyTag = tag.getList("pending_money_deliveries", Tag.TAG_COMPOUND);
                for (int i = 0; i < moneyTag.size(); i++) {
                    CompoundTag moneyEntry = moneyTag.getCompound(i);
                    try {
                        UUID playerId = UUID.fromString(moneyEntry.getString("player_id"));
                        double amount = moneyEntry.getDouble("amount");
                        String reason = moneyEntry.getString("reason");
                        data.pendingMoneyDeliveries.computeIfAbsent(playerId, k -> new ArrayList<>())
                                .add(new PendingMoney(amount, reason));
                    } catch (Exception e) {
                        SimUKraftExtra.LOGGER.warn("Failed to load pending money delivery: {}", e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            SimUKraftExtra.LOGGER.error("Failed to load market saved data, starting fresh: {}", e.getMessage());
        }
        return data;
    }

    public MarketSavedData() {
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag listingsTag = new ListTag();
        for (Map.Entry<UUID, MarketItem> entry : listings.entrySet()) {
            MarketItem item = entry.getValue();
            CompoundTag itemTag = new CompoundTag();
            itemTag.putString("listing_id", entry.getKey().toString());
            itemTag.putString("seller_city_id", item.sellerCityId().toString());
            itemTag.putString("seller_city_name", item.sellerCityName());
            itemTag.putInt("quantity", item.quantity());
            itemTag.putInt("remaining_quantity", item.remainingQuantity());
            itemTag.putDouble("price_per_unit", item.pricePerUnit());
            itemTag.putLong("created_at", item.createdAt());
            itemTag.putBoolean("buy_order", item.isBuyOrder());
            if (item.creatorPlayerId() != null) {
                itemTag.putString("creator_player_id", item.creatorPlayerId().toString());
            }
            itemTag.putBoolean("is_auction", item.isAuction());
            itemTag.putLong("end_time", item.endTime());
            itemTag.putDouble("min_bid_increment", item.minBidIncrement());
            itemTag.putDouble("current_highest_bid", item.currentHighestBid());
            if (item.highestBidderId() != null) {
                itemTag.putString("highest_bidder_id", item.highestBidderId().toString());
            }
            ListTag bidHistoryTag = new ListTag();
            for (MarketItem.Bid bid : item.bidHistory()) {
                bidHistoryTag.add(bid.toTag());
            }
            itemTag.put("bid_history", bidHistoryTag);

            ListTag messagesTag = new ListTag();
            for (MarketItem.Message msg : item.messages()) {
                messagesTag.add(msg.toTag());
            }
            itemTag.put("messages", messagesTag);

            ItemStack stack = item.itemStack();
            if (!stack.isEmpty()) {
                CompoundTag stackTag = new CompoundTag();
                stack.save(registries, stackTag);
                itemTag.put("item_stack", stackTag);
            }
            itemTag.putString("item_key", item.getItemKey());
            listingsTag.add(itemTag);
        }
        tag.put("listings", listingsTag);

        ListTag deliveriesTag = new ListTag();
        for (Map.Entry<UUID, List<PendingDelivery>> entry : pendingDeliveries.entrySet()) {
            for (PendingDelivery delivery : entry.getValue()) {
                CompoundTag deliveryTag = new CompoundTag();
                deliveryTag.putString("player_id", entry.getKey().toString());
                deliveryTag.putString("item_key", BuiltInRegistries.ITEM.getKey(delivery.item()).toString());
                deliveryTag.putInt("quantity", delivery.quantity());
                deliveriesTag.add(deliveryTag);
            }
        }
        tag.put("pending_deliveries", deliveriesTag);

        ListTag moneyTag = new ListTag();
        for (Map.Entry<UUID, List<PendingMoney>> entry : pendingMoneyDeliveries.entrySet()) {
            for (PendingMoney money : entry.getValue()) {
                CompoundTag moneyEntry = new CompoundTag();
                moneyEntry.putString("player_id", entry.getKey().toString());
                moneyEntry.putDouble("amount", money.amount());
                moneyEntry.putString("reason", money.reason());
                moneyTag.add(moneyEntry);
            }
        }
        tag.put("pending_money_deliveries", moneyTag);

        return tag;
    }

    public Map<UUID, MarketItem> getListings() {
        return listings;
    }

    public List<MarketItem> getActiveAuctions() {
        long now = System.currentTimeMillis();
        return listings.values().stream()
                .filter(item -> item.isAuction() && item.endTime() > now)
                .collect(Collectors.toList());
    }

    public List<MarketItem> getAuctionsByBidder(UUID bidderId) {
        return listings.values().stream()
                .filter(item -> item.isAuction() && item.bidHistory().stream().anyMatch(bid -> bid.bidderId().equals(bidderId)))
                .collect(Collectors.toList());
    }

    public void addPendingDelivery(UUID playerId, Item item, int quantity) {
        pendingDeliveries.computeIfAbsent(playerId, k -> new ArrayList<>())
                .add(new PendingDelivery(item, quantity));
    }

    public List<PendingDelivery> getAndClearPendingDeliveries(UUID playerId) {
        List<PendingDelivery> deliveries = pendingDeliveries.getOrDefault(playerId, Collections.emptyList());
        if (!deliveries.isEmpty()) {
            deliveries = new ArrayList<>(deliveries);
            pendingDeliveries.remove(playerId);
        }
        return deliveries;
    }

    public void addPendingMoney(UUID playerId, double amount, String reason) {
        pendingMoneyDeliveries.computeIfAbsent(playerId, k -> new ArrayList<>())
                .add(new PendingMoney(amount, reason));
    }

    public List<PendingMoney> getAndClearPendingMoney(UUID playerId) {
        List<PendingMoney> money = pendingMoneyDeliveries.getOrDefault(playerId, Collections.emptyList());
        if (!money.isEmpty()) {
            money = new ArrayList<>(money);
            pendingMoneyDeliveries.remove(playerId);
        }
        return money;
    }

    public static MarketSavedData get(net.minecraft.server.level.ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(MarketSavedData::create, MarketSavedData::load),
            DATA_NAME
        );
    }
}