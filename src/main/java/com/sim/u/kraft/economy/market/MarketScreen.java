package com.sim.u.kraft.economy.market;

import com.sim.u.kraft.extra.Config;
import com.sim.u.kraft.economy.market.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MarketScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xFFA0B0C0;
    
    private static final int BG_PRIMARY = 0xFF1A1A2E;
    private static final int BG_CARD = 0xFF1E293B;
    private static final int BG_CARD_HOVER = 0xFF2D3A4F;
    private static final int BG_CARD_SELECTED = 0xFF1A4A7A;
    
    private static final int HEADER_BG_TOP = 0xFF2A2A4E;
    private static final int HEADER_BG_BOTTOM = 0xFF1A1A2E;
    
    private static final int ACCENT_COLOR = 0xFF00D4FF;
    
    private static final int BORDER_COLOR = 0xFF2A4A6A;
    
    private static final int BUY_ORDER_BORDER_COLOR = 0xFFFF5252;
    
    private static final int STATUS_SUCCESS = 0xFF4CAF50;
    private static final int STATUS_ERROR = 0xFFFF5252;
    
    private static final int ROUND_RADIUS = 8;

    private Button backButton;
    private Button searchButton;

    private EditBox searchInput;

    private List<MarketItemsResponsePacket.ListingInfo> listings = new ArrayList<>();
    private MarketItemsResponsePacket.ListingInfo selectedListing = null;

    private String statusMessage = "";
    private int statusColor = TEXT_COLOR;

    private int scrollOffset = 0;
    private boolean isDraggingScrollbar = false;
    private int gridTop;
    private int gridBottom;
    private int gridWidth;
    private int gridHeight;

    private int imageWidth = 800;
    private int imageHeight = 600;

    // ======== FPS 优化：渲染缓存 ========
    private final Map<String, String> displayNameCache = new HashMap<>();
    private String cachedBuyOrderText;
    private String cachedSellOrderText;

    public MarketScreen() {
        super(Component.translatable("screen.simukraftextra.market"));
    }

    @Override
    protected void init() {
        super.init();
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        backButton = createModernButton(Component.translatable("button.simukraftextra.back"), leftPos + 10, topPos + 50, 70, 24, btn -> openEconomyScreen());
        addRenderableWidget(backButton);

        searchInput = new EditBox(font, leftPos + 90, topPos + 50, 250, 24, Component.translatable("screen.simukraftextra.search"));
        searchInput.setMaxLength(30);
        searchInput.setBordered(true);
        addRenderableWidget(searchInput);

        searchButton = createModernButton(Component.translatable("button.simukraftextra.search"), leftPos + 350, topPos + 50, 70, 24, btn -> searchMarket());
        addRenderableWidget(searchButton);

        if (Config.ENABLE_AUCTION.get()) {
            Button auctionButton = createModernButton(Component.translatable("button.simukraftextra.auction"), leftPos + 430, topPos + 50, 80, 24, btn -> openAuctionScreen());
            addRenderableWidget(auctionButton);
        }

        int leftPanelX = leftPos + 10;
        int panelStartY = topPos + 95;

        Button buyOrderButton = createModernButton(Component.translatable("button.simukraftextra.buy_order"), leftPanelX, panelStartY + 15, 85, 22, btn -> openItemSelectScreen());
        addRenderableWidget(buyOrderButton);

        gridTop = topPos + 95;
        gridBottom = topPos + imageHeight - 150;
        gridWidth = imageWidth - 300;
        gridHeight = gridBottom - gridTop;

        // FPS 优化：初始化翻译缓存
        cachedBuyOrderText = Component.translatable("screen.simukraftextra.buy_order").getString();
        cachedSellOrderText = Component.translatable("screen.simukraftextra.sell_order").getString();

        refreshMarket();
    }

    private Button createModernButton(Component text, int x, int y, int width, int height, Button.OnPress onPress) {
        return Button.builder(text, onPress)
                .bounds(x, y, width, height)
                .build();
    }

    private void refreshMarket() {
        GetMarketItemsPacket.send("");
        statusMessage = Component.translatable("message.simukraftextra.market.loading").getString();
        statusColor = TEXT_COLOR;
    }

    private void searchMarket() {
        String query = searchInput.getValue().trim();
        GetMarketItemsPacket.send(query);
        statusMessage = Component.translatable("message.simukraftextra.market.searching").getString();
        statusColor = TEXT_COLOR;
    }

    private void openItemSelectScreen() {
        Minecraft.getInstance().setScreen(new ItemSelectScreen(new ItemSelectScreen.ItemSelectCallback() {
            @Override
            public void onItemSelected(ItemStack item, int quantity, double pricePerUnit) {
                statusMessage = "已选择收购物品: " + item.getDisplayName().getString();
                statusColor = STATUS_SUCCESS;
                Minecraft.getInstance().setScreen(MarketScreen.this);
            }

            @Override
            public void onCreateBuyOrder(ItemStack item, int quantity, double pricePerUnit) {
                createBuyOrder(item, quantity, pricePerUnit);
                Minecraft.getInstance().setScreen(MarketScreen.this);
            }

            @Override
            public void onSellItem(ItemStack item, int quantity, double pricePerUnit) {
                sellItem(item, quantity, pricePerUnit);
                Minecraft.getInstance().setScreen(MarketScreen.this);
            }

            @Override
            public void onCancel() {
                Minecraft.getInstance().setScreen(MarketScreen.this);
            }
        }));
    }

    private void openAuctionScreen() {
        Minecraft.getInstance().setScreen(new AuctionScreen(this));
    }

    public void updateListings(List<MarketItemsResponsePacket.ListingInfo> listings) {
        this.listings = new ArrayList<>(listings);
        this.scrollOffset = 0;
        this.selectedListing = null;
        statusMessage = Component.translatable("message.simukraftextra.market.item_count", listings.size()).getString();
        statusColor = TEXT_COLOR;
    }

    private void openEconomyScreen() {
        Minecraft.getInstance().setScreen(new com.sim.u.kraft.feeding.EconomyScreen());
    }

    private void createBuyOrder(ItemStack item, int quantity, double pricePerUnit) {
        if (item.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.market.select_item_first").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (quantity <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.market.quantity_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (pricePerUnit <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.market.price_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        ResourceLocation itemKey = BuiltInRegistries.ITEM.getKey(item.getItem());
        CreateBuyOrderPacket.send(itemKey.toString(), quantity, pricePerUnit);
        statusMessage = "创建收购订单中...";
        statusColor = TEXT_COLOR;
    }

    private void sellItem(ItemStack item, int quantity, double pricePerUnit) {
        if (item.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.market.select_item_first").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (quantity <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.market.quantity_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (pricePerUnit <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.market.price_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        ResourceLocation itemKey = BuiltInRegistries.ITEM.getKey(item.getItem());
        SellItemPacket.send(itemKey.toString(), quantity, pricePerUnit);
        statusMessage = "出售物品中...";
        statusColor = TEXT_COLOR;
    }

    public void onMarketResult(MarketResultPacket.ResultType type, boolean success, String message) {
        if (success) {
            statusMessage = switch (type) {
                case SELL -> Component.translatable("message.simukraftextra.market.sell_success").getString();
                case BUY, DELIST, RESTOCK -> message;
            };
            statusColor = STATUS_SUCCESS;
            refreshMarket();
        } else {
            statusMessage = message;
            statusColor = STATUS_ERROR;
        }
    }

    public void updateAuctions(List<AuctionListPacket.AuctionInfo> auctions) {
        statusMessage = Component.translatable("message.simukraftextra.auction.count", auctions.size()).getString();
        statusColor = TEXT_COLOR;
    }

    public void onAuctionEnd(UUID listingId, boolean success, String winnerName, double finalPrice, String itemKey) {
        String displayName = getItemDisplayName(itemKey);
        if (success) {
            statusMessage = Component.translatable("message.simukraftextra.auction.ended_success", displayName, winnerName, finalPrice).getString();
            statusColor = STATUS_SUCCESS;
        } else {
            statusMessage = Component.translatable("message.simukraftextra.auction.ended_failed", displayName).getString();
            statusColor = STATUS_ERROR;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int leftPos = (this.width - imageWidth) / 2;

        if (mouseX >= leftPos + 150 && mouseX <= leftPos + imageWidth - 10
                && mouseY >= gridTop && mouseY <= gridBottom) {
            int cardHeight = 92;
            int maxScroll = Math.max(0, (listings.size() + 3) / 4 * cardHeight - gridHeight);
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - deltaY * cardHeight));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDraggingScrollbar) {
            int cardHeight = 92;
            int totalHeight = (listings.size() + 3) / 4 * cardHeight;
            int maxScroll = Math.max(0, totalHeight - gridHeight);
            float scrollPercent = (float)(mouseY - gridTop) / gridHeight;
            scrollOffset = (int)(scrollPercent * maxScroll);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        isDraggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int leftPos = (this.width - imageWidth) / 2;

            int cardWidth = 150;
            int cardHeight = 92;
            int cardGap = 10;
            int cols = 4;
            int visibleRows = gridHeight / cardHeight;
            int startRow = scrollOffset / cardHeight;
            int endRow = Math.min(startRow + visibleRows + 1, (listings.size() + cols - 1) / cols);

            int x = leftPos + 150;
            int y = gridTop;

            for (int row = startRow; row < endRow; row++) {
                for (int col = 0; col < cols; col++) {
                    int index = row * cols + col;
                    if (index >= listings.size()) break;

                    MarketItemsResponsePacket.ListingInfo info = listings.get(index);
                    int cardX = x + col * (cardWidth + cardGap);
                    int cardY = y + (row - startRow) * cardHeight;

                    if (cardY > gridBottom) break;

                    if (mouseX >= cardX && mouseX <= cardX + cardWidth
                            && mouseY >= cardY && mouseY <= cardY + cardHeight) {
                        Minecraft.getInstance().setScreen(new BuyItemScreen(this, info));
                        return true;
                    }
                }
            }

            int scrollbarWidth = 6;
            int scrollbarX = leftPos + imageWidth - 12;
            if ((listings.size() + cols - 1) / cols * cardHeight > gridHeight) {
                if (mouseX >= scrollbarX - 2 && mouseX <= scrollbarX + scrollbarWidth + 2
                        && mouseY >= gridTop && mouseY <= gridBottom) {
                    isDraggingScrollbar = true;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private String getItemDisplayName(String itemKey) {
        String cached = displayNameCache.get(itemKey);
        if (cached != null) return cached;
        try {
            String[] parts = itemKey.split(":");
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(parts[0], parts.length > 1 ? parts[1] : "");
            Item item = BuiltInRegistries.ITEM.get(loc);
            String name = item.getDefaultInstance().getDisplayName().getString();
            displayNameCache.put(itemKey, name);
            return name;
        } catch (Exception e) {
            displayNameCache.put(itemKey, itemKey);
            return itemKey;
        }
    }

    private ItemStack getItemStack(MarketItemsResponsePacket.ListingInfo info) {
        return info.itemStack() != null ? info.itemStack() : ItemStack.EMPTY;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        drawShadow(guiGraphics, leftPos + 4, topPos + 4, imageWidth, imageHeight);
        
        drawRoundedRect(guiGraphics, leftPos, topPos, imageWidth, imageHeight, ROUND_RADIUS, BG_PRIMARY);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);

        drawGradientRect(guiGraphics, leftPos, topPos, leftPos + imageWidth, topPos + 44, HEADER_BG_TOP, HEADER_BG_BOTTOM);
        
        Component title = Component.translatable("screen.simukraftextra.market");
        int titleWidth = font.width(title);
        guiGraphics.drawString(font, title, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 16, TEXT_COLOR, false);

        drawSearchBox(guiGraphics, leftPos, topPos);

        drawListingGrid(guiGraphics, mouseX, mouseY, leftPos, topPos);

        drawRightPanel(guiGraphics, mouseX, mouseY, leftPos, topPos);

        if (!statusMessage.isEmpty()) {
            int msgWidth = font.width(statusMessage);
            int msgX = leftPos + imageWidth / 2 - msgWidth / 2;
            int msgY = topPos + imageHeight - 40;
            
            drawRoundedRect(guiGraphics, msgX - 8, msgY - 4, msgWidth + 16, 20, 4, 0x88000000);
            guiGraphics.drawString(font, statusMessage, msgX, msgY, statusColor, false);
        }

        ItemStack hoveredItem = getHoveredItem(mouseX, mouseY, leftPos, topPos);
        if (hoveredItem != null) {
            guiGraphics.renderTooltip(font, hoveredItem, mouseX, mouseY);
        }
    }

    private ItemStack getHoveredItem(int mouseX, int mouseY, int leftPos, int topPos) {
        int cardWidth = 150;
        int cardHeight = 92;
        int cardGap = 10;
        int cols = 4;
        int visibleRows = gridHeight / cardHeight;
        int startRow = scrollOffset / cardHeight;
        int endRow = Math.min(startRow + visibleRows + 1, (listings.size() + cols - 1) / cols);

        int x = leftPos + 150;
        int y = gridTop;

        for (int row = startRow; row < endRow; row++) {
            for (int col = 0; col < cols; col++) {
                int index = row * cols + col;
                if (index >= listings.size()) break;

                MarketItemsResponsePacket.ListingInfo info = listings.get(index);
                int cardX = x + col * (cardWidth + cardGap);
                int cardY = y + (row - startRow) * cardHeight;

                if (cardY > gridBottom) break;

                int itemX = cardX + cardWidth / 2 - 13;
                int itemY = cardY + 10;
                int itemSize = 26;

                if (mouseX >= itemX && mouseX <= itemX + itemSize
                        && mouseY >= itemY && mouseY <= itemY + itemSize) {
                    return getItemStack(info);
                }
            }
        }
        return null;
    }

    private void drawSearchBox(GuiGraphics guiGraphics, int leftPos, int topPos) {
    }

    private void drawListingGrid(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        int cardWidth = 150;
        int cardHeight = 92;
        int cardGap = 10;
        int cols = 4;
        int visibleRows = gridHeight / cardHeight;
        int startRow = scrollOffset / cardHeight;
        int endRow = Math.min(startRow + visibleRows + 1, (listings.size() + cols - 1) / cols);

        int x = leftPos + 150;
        int y = gridTop;

        for (int row = startRow; row < endRow; row++) {
            for (int col = 0; col < cols; col++) {
                int index = row * cols + col;
                if (index >= listings.size()) break;

                MarketItemsResponsePacket.ListingInfo info = listings.get(index);
                int cardX = x + col * (cardWidth + cardGap);
                int cardY = y + (row - startRow) * cardHeight;

                if (cardY > gridBottom) break;

                boolean isMouseOver = mouseX >= cardX && mouseX <= cardX + cardWidth
                        && mouseY >= cardY && mouseY <= cardY + cardHeight;

                boolean isSelected = selectedListing != null && selectedListing.listingId().equals(info.listingId());

                int bgColor = isSelected ? BG_CARD_SELECTED : (isMouseOver ? BG_CARD_HOVER : BG_CARD);

                drawRoundedRect(guiGraphics, cardX, cardY, cardWidth, cardHeight, 6, bgColor);

                if (isSelected) {
                    guiGraphics.fill(cardX, cardY, cardX + 3, cardY + cardHeight, ACCENT_COLOR);
                }

                ItemStack itemStack = getItemStack(info);
                if (!itemStack.isEmpty()) {
                    guiGraphics.pose().pushPose();
                    guiGraphics.pose().translate(cardX + cardWidth / 2 - 16, cardY + 10, 0);
                    guiGraphics.pose().scale(0.8f, 0.8f, 0.8f);
                    guiGraphics.renderItem(itemStack, -16, -16);
                    guiGraphics.renderItemDecorations(font, itemStack, -16, -16);
                    guiGraphics.pose().popPose();
                }

                String itemName = getItemDisplayName(info.itemKey());
                if (itemName.length() > 18) {
                    itemName = itemName.substring(0, 15) + "...";
                }
                int nameWidth = font.width(itemName);
                guiGraphics.drawString(font, itemName, cardX + cardWidth / 2 - nameWidth / 2, cardY + 42, TEXT_COLOR, false);

                String tradeType = info.buyOrder() ? cachedBuyOrderText : cachedSellOrderText;
                int tradeTypeWidth = font.width(tradeType);
                int tradeTypeColor = info.buyOrder() ? BUY_ORDER_BORDER_COLOR : 0xFF4CAF50;
                guiGraphics.drawString(font, tradeType, cardX + cardWidth / 2 - tradeTypeWidth / 2, cardY + 54, tradeTypeColor, false);

                String priceText = info.pricePerUnit() + " 金币";
                int priceWidth = font.width(priceText);
                guiGraphics.drawString(font, priceText, cardX + cardWidth / 2 - priceWidth / 2, cardY + 67, ACCENT_COLOR, false);

                String stockText = info.remainingQuantity() + "/" + info.quantity();
                int stockWidth = font.width(stockText);
                guiGraphics.drawString(font, stockText, cardX + cardWidth / 2 - stockWidth / 2, cardY + 81, TEXT_COLOR_DARK, false);
            }
        }

        if ((listings.size() + cols - 1) / cols * cardHeight > gridHeight) {
            int scrollbarWidth = 6;
            int scrollbarX = leftPos + imageWidth - 12;
            int scrollbarHeight = Math.max(20, (int) ((float) gridHeight / ((listings.size() + cols - 1) / cols * cardHeight) * gridHeight));
            int scrollbarY = gridTop + (int) ((float) scrollOffset / ((listings.size() + cols - 1) / cols * cardHeight - gridHeight) * (gridHeight - scrollbarHeight));

            drawRoundedRect(guiGraphics, scrollbarX - 2, gridTop, scrollbarWidth + 4, gridHeight, 3, 0xFF2A2A4A);
            drawRoundedRect(guiGraphics, scrollbarX, scrollbarY, scrollbarWidth, scrollbarHeight, 3, ACCENT_COLOR);
        }

        if (listings.isEmpty()) {
            Component emptyText = Component.translatable("message.simukraftextra.market.no_items");
            guiGraphics.drawString(font, emptyText, x + gridWidth / 2 - font.width(emptyText) / 2, gridTop + gridHeight / 2 - 8, TEXT_COLOR_DARK, false);
        }
    }

    private void drawRightPanel(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xAA000000);
    }

    private void drawRoundedRect(GuiGraphics guiGraphics, int x, int y, int width, int height, int radius, int color) {
        if (color == 0) return;
        
        guiGraphics.fill(x + radius, y, x + width - radius, y + height, color);
        guiGraphics.fill(x, y + radius, x + width, y + height - radius, color);
        
        guiGraphics.fill(x, y, x + radius, y + radius, color);
        guiGraphics.fill(x + width - radius, y, x + width, y + radius, color);
        guiGraphics.fill(x, y + height - radius, x + radius, y + height, color);
        guiGraphics.fill(x + width - radius, y + height - radius, x + width, y + height, color);
    }

    private void drawGradientRect(GuiGraphics guiGraphics, int x1, int y1, int x2, int y2, int topColor, int bottomColor) {
        int steps = 20;
        float stepHeight = (float) (y2 - y1) / steps;
        
        int topA = (topColor >> 24) & 0xFF;
        int topR = (topColor >> 16) & 0xFF;
        int topG = (topColor >> 8) & 0xFF;
        int topB = topColor & 0xFF;
        
        int bottomA = (bottomColor >> 24) & 0xFF;
        int bottomR = (bottomColor >> 16) & 0xFF;
        int bottomG = (bottomColor >> 8) & 0xFF;
        int bottomB = bottomColor & 0xFF;
        
        for (int i = 0; i < steps; i++) {
            float t = (float) i / steps;
            int a = (int) (topA + (bottomA - topA) * t);
            int r = (int) (topR + (bottomR - topR) * t);
            int g = (int) (topG + (bottomG - topG) * t);
            int b = (int) (topB + (bottomB - topB) * t);
            int color = (a << 24) | (r << 16) | (g << 8) | b;
            
            int y = y1 + (int) (i * stepHeight);
            guiGraphics.fill(x1, y, x2, y + (int) stepHeight + 1, color);
        }
    }

    private void drawShadow(GuiGraphics guiGraphics, int x, int y, int width, int height) {
        guiGraphics.fill(x + 2, y + height, x + width + 2, y + height + 4, 0x33000000);
        guiGraphics.fill(x + width, y + 2, x + width + 4, y + height + 2, 0x33000000);
    }
}