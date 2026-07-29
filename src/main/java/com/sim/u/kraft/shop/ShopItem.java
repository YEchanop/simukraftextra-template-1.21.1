package com.sim.u.kraft.shop;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class ShopItem {
    public enum BuyPermission {
        CITIZEN_ONLY,
        PLAYER_ONLY,
        BOTH
    }

    public static final int STACK_SIZE = 64;

    private final String itemKey;
    private final double buyPrice;
    private final double sellPrice;
    private final double buyPricePerStack;
    private final double sellPricePerStack;
    private final int maxBuyQuantity;
    private final int maxSellQuantity;
    private final boolean unlimitedBuy;
    private final boolean unlimitedSell;
    private final BuyPermission buyPermission;

    public ShopItem(String itemKey, double buyPrice, double sellPrice) {
        this(itemKey, buyPrice, sellPrice, buyPrice * STACK_SIZE, sellPrice * STACK_SIZE, 64, 64, false, false, BuyPermission.BOTH);
    }

    public ShopItem(String itemKey, double buyPrice, double sellPrice, int maxBuyQuantity, int maxSellQuantity) {
        this(itemKey, buyPrice, sellPrice, buyPrice * STACK_SIZE, sellPrice * STACK_SIZE, maxBuyQuantity, maxSellQuantity, false, false, BuyPermission.BOTH);
    }

    public ShopItem(String itemKey, double buyPrice, double sellPrice, int maxBuyQuantity, int maxSellQuantity, boolean unlimitedBuy, boolean unlimitedSell) {
        this(itemKey, buyPrice, sellPrice, buyPrice * STACK_SIZE, sellPrice * STACK_SIZE, maxBuyQuantity, maxSellQuantity, unlimitedBuy, unlimitedSell, BuyPermission.BOTH);
    }

    public ShopItem(String itemKey, double buyPrice, double sellPrice, double buyPricePerStack, double sellPricePerStack, int maxBuyQuantity, int maxSellQuantity, boolean unlimitedBuy, boolean unlimitedSell, BuyPermission buyPermission) {
        this.itemKey = itemKey;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.buyPricePerStack = buyPricePerStack;
        this.sellPricePerStack = sellPricePerStack;
        this.maxBuyQuantity = maxBuyQuantity;
        this.maxSellQuantity = maxSellQuantity;
        this.unlimitedBuy = unlimitedBuy;
        this.unlimitedSell = unlimitedSell;
        this.buyPermission = buyPermission != null ? buyPermission : BuyPermission.BOTH;
    }

    public String itemKey() {
        return itemKey;
    }

    public double buyPrice() {
        return buyPrice;
    }

    public double sellPrice() {
        return sellPrice;
    }

    public double buyPricePerStack() {
        return buyPricePerStack;
    }

    public double sellPricePerStack() {
        return sellPricePerStack;
    }

    public int maxBuyQuantity() {
        return maxBuyQuantity;
    }

    public int maxSellQuantity() {
        return maxSellQuantity;
    }

    public boolean unlimitedBuy() {
        return unlimitedBuy;
    }

    public boolean unlimitedSell() {
        return unlimitedSell;
    }

    public BuyPermission buyPermission() {
        return buyPermission;
    }

    public Item getItem() {
        int colonIndex = itemKey.indexOf(':');
        String namespace = colonIndex >= 0 ? itemKey.substring(0, colonIndex) : "minecraft";
        String path = colonIndex >= 0 ? itemKey.substring(colonIndex + 1) : itemKey;
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path)).orElse(null);
    }

    public ItemStack createStack(int count) {
        Item item = getItem();
        if (item == null) return ItemStack.EMPTY;
        return new ItemStack(item, count);
    }

    public String getItemName() {
        Item item = getItem();
        if (item != null) {
            return item.getDefaultInstance().getDisplayName().getString();
        }
        int colonIndex = itemKey.indexOf(':');
        String namespace = colonIndex >= 0 ? itemKey.substring(0, colonIndex) : "minecraft";
        String path = colonIndex >= 0 ? itemKey.substring(colonIndex + 1) : itemKey;
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(namespace, path);
        Block block = BuiltInRegistries.BLOCK.getOptional(rl).orElse(null);
        if (block != null) {
            return block.getName().getString();
        }
        String transKey = "block." + namespace + "." + path;
        try {
            String translated = Component.translatable(transKey).getString();
            if (!translated.equals(transKey)) return translated;
        } catch (Exception ignored) {}
        transKey = "item." + namespace + "." + path;
        try {
            String translated = Component.translatable(transKey).getString();
            if (!translated.equals(transKey)) return translated;
        } catch (Exception ignored) {}
        return itemKey;
    }

    public double buyPriceForQuantity(int quantity) {
        return buyPrice * quantity;
    }

    public double sellPriceForQuantity(int quantity) {
        return sellPrice * quantity;
    }
}