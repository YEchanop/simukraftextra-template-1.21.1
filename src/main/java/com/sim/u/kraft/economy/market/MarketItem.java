package com.sim.u.kraft.economy.market;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class MarketItem {

    public record Bid(UUID bidderId, double amount, long bidTime) {
        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("bidder_id", bidderId.toString());
            tag.putDouble("amount", amount);
            tag.putLong("bid_time", bidTime);
            return tag;
        }

        public static Bid fromTag(CompoundTag tag) {
            return new Bid(
                    UUID.fromString(tag.getString("bidder_id")),
                    tag.getDouble("amount"),
                    tag.getLong("bid_time")
            );
        }
    }

    public record Message(UUID messageId, UUID senderId, String senderName, String content, long timestamp, UUID replyTo) {
        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("message_id", messageId.toString());
            tag.putString("sender_id", senderId.toString());
            tag.putString("sender_name", senderName);
            tag.putString("content", content);
            tag.putLong("timestamp", timestamp);
            if (replyTo != null) {
                tag.putString("reply_to", replyTo.toString());
            }
            return tag;
        }

        public static Message fromTag(CompoundTag tag) {
            return new Message(
                    UUID.fromString(tag.getString("message_id")),
                    UUID.fromString(tag.getString("sender_id")),
                    tag.getString("sender_name"),
                    tag.getString("content"),
                    tag.getLong("timestamp"),
                    tag.contains("reply_to") ? UUID.fromString(tag.getString("reply_to")) : null
            );
        }
    }

    private final UUID listingId;
    private final UUID sellerCityId;
    private final String sellerCityName;
    private final UUID creatorPlayerId;
    private final ItemStack itemStack;
    private final int quantity;
    private final int remainingQuantity;
    private final double pricePerUnit;
    private final long createdAt;
    private final boolean buyOrder;
    private final boolean isAuction;
    private final long endTime;
    private final double minBidIncrement;
    private final double currentHighestBid;
    private final UUID highestBidderId;
    private final List<Bid> bidHistory;
    private final List<Message> messages;

    public MarketItem(UUID listingId, UUID sellerCityId, String sellerCityName, Item item, int quantity, double pricePerUnit) {
        this(listingId, sellerCityId, sellerCityName, null, new ItemStack(item, quantity), quantity, quantity, pricePerUnit, System.currentTimeMillis(), false);
    }

    public MarketItem(UUID listingId, UUID sellerCityId, String sellerCityName, Item item, int quantity, int remainingQuantity, double pricePerUnit, long createdAt) {
        this(listingId, sellerCityId, sellerCityName, null, new ItemStack(item, quantity), quantity, remainingQuantity, pricePerUnit, createdAt, false);
    }

    public MarketItem(UUID listingId, UUID sellerCityId, String sellerCityName, Item item, int quantity, int remainingQuantity, double pricePerUnit, long createdAt, boolean buyOrder) {
        this(listingId, sellerCityId, sellerCityName, null, new ItemStack(item, quantity), quantity, remainingQuantity, pricePerUnit, createdAt, buyOrder);
    }

    public MarketItem(UUID listingId, UUID sellerCityId, String sellerCityName, UUID creatorPlayerId, Item item, int quantity, int remainingQuantity, double pricePerUnit, long createdAt, boolean buyOrder) {
        this(listingId, sellerCityId, sellerCityName, creatorPlayerId, new ItemStack(item, quantity), quantity, remainingQuantity, pricePerUnit, createdAt, buyOrder, false, 0L, 0.0, 0.0, null, null, null);
    }

    public MarketItem(UUID listingId, UUID sellerCityId, String sellerCityName, UUID creatorPlayerId, ItemStack itemStack, int quantity, int remainingQuantity, double pricePerUnit, long createdAt, boolean buyOrder) {
        this(listingId, sellerCityId, sellerCityName, creatorPlayerId, itemStack, quantity, remainingQuantity, pricePerUnit, createdAt, buyOrder, false, 0L, 0.0, 0.0, null, null, null);
    }

    public MarketItem(UUID listingId, UUID sellerCityId, String sellerCityName, UUID creatorPlayerId, ItemStack itemStack, int quantity, int remainingQuantity, double pricePerUnit, long createdAt, boolean buyOrder,
                      boolean isAuction, long endTime, double minBidIncrement, double currentHighestBid, UUID highestBidderId, List<Bid> bidHistory, List<Message> messages) {
        this.listingId = listingId;
        this.sellerCityId = sellerCityId;
        this.sellerCityName = sellerCityName;
        this.creatorPlayerId = creatorPlayerId;
        this.itemStack = itemStack.copy();
        this.itemStack.setCount(1);
        this.quantity = quantity;
        this.remainingQuantity = remainingQuantity;
        this.pricePerUnit = pricePerUnit;
        this.createdAt = createdAt;
        this.buyOrder = buyOrder;
        this.isAuction = isAuction;
        this.endTime = endTime;
        this.minBidIncrement = minBidIncrement;
        this.currentHighestBid = currentHighestBid;
        this.highestBidderId = highestBidderId;
        this.bidHistory = bidHistory != null ? new ArrayList<>(bidHistory) : new ArrayList<>();
        this.messages = messages != null ? new ArrayList<>(messages) : new ArrayList<>();
    }

    public UUID listingId() {
        return listingId;
    }

    public UUID sellerCityId() {
        return sellerCityId;
    }

    public String sellerCityName() {
        return sellerCityName;
    }

    public Item item() {
        return itemStack.getItem();
    }

    public ItemStack itemStack() {
        return itemStack.copy();
    }

    public int quantity() {
        return quantity;
    }

    public int remainingQuantity() {
        return remainingQuantity;
    }

    public double pricePerUnit() {
        return pricePerUnit;
    }

    public long createdAt() {
        return createdAt;
    }

    public boolean isBuyOrder() {
        return buyOrder;
    }

    public UUID creatorPlayerId() {
        return creatorPlayerId;
    }

    public boolean isAuction() {
        return isAuction;
    }

    public long endTime() {
        return endTime;
    }

    public double minBidIncrement() {
        return minBidIncrement;
    }

    public double currentHighestBid() {
        return currentHighestBid;
    }

    public UUID highestBidderId() {
        return highestBidderId;
    }

    public List<Bid> bidHistory() {
        return Collections.unmodifiableList(bidHistory);
    }

    public List<Message> messages() {
        return Collections.unmodifiableList(messages);
    }

    public MarketItem withNewBid(UUID bidderId, double amount, long bidTime) {
        Bid newBid = new Bid(bidderId, amount, bidTime);
        List<Bid> newHistory = new ArrayList<>(this.bidHistory);
        newHistory.add(newBid);
        return new MarketItem(listingId, sellerCityId, sellerCityName, creatorPlayerId, itemStack, quantity, remainingQuantity, pricePerUnit, createdAt, buyOrder,
                isAuction, endTime, minBidIncrement, amount, bidderId, newHistory, messages);
    }

    public MarketItem withNewMessage(Message message) {
        List<Message> newMessages = new ArrayList<>(this.messages);
        newMessages.add(message);
        return new MarketItem(listingId, sellerCityId, sellerCityName, creatorPlayerId, itemStack, quantity, remainingQuantity, pricePerUnit, createdAt, buyOrder,
                isAuction, endTime, minBidIncrement, currentHighestBid, highestBidderId, bidHistory, newMessages);
    }

    public double totalPrice() {
        return pricePerUnit * remainingQuantity;
    }

    public MarketItem withRemainingQuantity(int newQuantity) {
        return new MarketItem(listingId, sellerCityId, sellerCityName, creatorPlayerId, itemStack, quantity, newQuantity, pricePerUnit, createdAt, buyOrder, isAuction, endTime, minBidIncrement, currentHighestBid, highestBidderId, bidHistory, messages);
    }

    public ItemStack createStack(int count) {
        ItemStack stack = itemStack.copy();
        stack.setCount(count);
        return stack;
    }

    public String getItemName() {
        return itemStack.getDisplayName().getString();
    }

    public String getItemKey() {
        return BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString();
    }

    public double priceForQuantity(int qty) {
        return pricePerUnit * qty;
    }
}
