package com.sim.u.kraft.economy.market;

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

public class BuyItemScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xFFA0B0C0;
    
    private static final int BG_PRIMARY = 0xFF1A1A2E;
    
    private static final int ACCENT_COLOR = 0xFF00D4FF;
    private static final int BORDER_COLOR = 0xFF2A4A6A;
    
    private static final int BUY_ORDER_BORDER_COLOR = 0xFFFF5252;
    
    private static final int STATUS_SUCCESS = 0xFF4CAF50;
    private static final int STATUS_ERROR = 0xFFFF5252;
    
    private static final int ROUND_RADIUS = 8;
    private static final int INVENTORY_SLOT_SIZE = 18;

    private final Screen parentScreen;
    private MarketItemsResponsePacket.ListingInfo listing;

    private Button backButton;
    private Button buyButton;
    private Button delistButton;
    private Button restockButton;

    private EditBox buyQuantityInput;
    private EditBox restockQuantityInput;

    private String statusMessage = "";
    private int statusColor = TEXT_COLOR;

    private int imageWidth = 550;
    private int imageHeight = 500;
    
    private int inventoryTop;
    private boolean showInventory = false;

    private List<MessagesResponsePacket.MessageInfo> messages = new ArrayList<>();
    private EditBox messageInput;
    private Button sendMessageButton;
    private int messageScrollOffset = 0;
    private int messagesTop;
    private int messagesBottom;

    // ======== FPS 优化：渲染缓存 ========
    private final Map<String, String> displayNameCache = new HashMap<>();
    private final Map<String, ItemStack> itemStackCache = new HashMap<>();
    private String cachedTitleText;
    private String cachedBuyOrderText;
    private String cachedSellOrderText;
    private String cachedBuyQuantityLabelText;
    private String cachedRestockQuantityLabelText;
    private String cachedInventoryText;
    private String cachedMessagesText;

    private boolean isOwnListing() {
        return listing.creatorPlayerId() != null && 
               Minecraft.getInstance().player != null && 
               listing.creatorPlayerId().equals(Minecraft.getInstance().player.getUUID());
    }

    public BuyItemScreen(Screen parentScreen, MarketItemsResponsePacket.ListingInfo listing) {
        super(Component.translatable("screen.simukraftextra.buy_item"));
        this.parentScreen = parentScreen;
        this.listing = listing;
    }

    @Override
    protected void init() {
        super.init();

        // FPS 优化：初始化翻译缓存
        cachedTitleText = Component.translatable("screen.simukraftextra.buy_item").getString();
        cachedBuyOrderText = Component.translatable("screen.simukraftextra.buy_order").getString();
        cachedSellOrderText = Component.translatable("screen.simukraftextra.sell_order").getString();
        cachedBuyQuantityLabelText = Component.translatable("screen.simukraftextra.buy_quantity_label").getString();
        cachedRestockQuantityLabelText = Component.translatable("screen.simukraftextra.restock_quantity_label").getString();
        cachedInventoryText = Component.translatable("screen.simukraftextra.inventory").getString();
        cachedMessagesText = Component.translatable("screen.simukraftextra.messages").getString();
        displayNameCache.clear();
        itemStackCache.clear();

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        backButton = Button.builder(Component.translatable("button.simukraftextra.back"), (btn) -> Minecraft.getInstance().setScreen(parentScreen))
                .bounds(leftPos + 15, topPos + imageHeight - 35, 80, 24)
                .build();
        addRenderableWidget(backButton);

        int centerX = leftPos + 200;

        buyQuantityInput = new EditBox(font, centerX - 45, topPos + 230, 90, 24, Component.translatable("screen.simukraftextra.buy_quantity"));
        buyQuantityInput.setMaxLength(10);
        buyQuantityInput.setValue("1");
        buyQuantityInput.setBordered(true);
        addRenderableWidget(buyQuantityInput);

        buyButton = Button.builder(Component.translatable("button.simukraftextra.buy"), (btn) -> buyItem())
                .bounds(centerX - 45, topPos + 270, 90, 28)
                .build();
        addRenderableWidget(buyButton);

        Button buyAllButton = Button.builder(Component.translatable("button.simukraftextra.buy_all"), (btn) -> buyAllItem())
                .bounds(centerX + 50, topPos + 270, 90, 28)
                .build();
        addRenderableWidget(buyAllButton);

        if (isOwnListing()) {
            buyButton.active = false;
            buyButton.setMessage(Component.translatable("button.simukraftextra.cannot_buy_own"));
            restockQuantityInput = new EditBox(font, centerX - 45, topPos + 280, 90, 24, Component.translatable("screen.simukraftextra.restock_quantity"));
            restockQuantityInput.setMaxLength(10);
            restockQuantityInput.setValue("1");
            restockQuantityInput.setBordered(true);
            addRenderableWidget(restockQuantityInput);

            restockButton = Button.builder(Component.translatable("button.simukraftextra.restock"), (btn) -> restockItem())
                    .bounds(leftPos + 30, topPos + 360, 140, 28)
                    .build();
            addRenderableWidget(restockButton);

            delistButton = Button.builder(Component.translatable("button.simukraftextra.delist"), (btn) -> delistItem())
                    .bounds(centerX + 20, topPos + 360, 140, 28)
                    .build();
            addRenderableWidget(delistButton);
            
            Button inventoryButton = Button.builder(Component.translatable("button.simukraftextra.inventory"), (btn) -> {
                showInventory = !showInventory;
            })
                    .bounds(leftPos + imageWidth - 100, topPos + 15, 85, 24)
                    .build();
            addRenderableWidget(inventoryButton);
        }
        
        inventoryTop = topPos + 50;

        messagesTop = topPos + 380;
        messagesBottom = topPos + imageHeight - 45;

        int messagePanelWidth = imageWidth - 30;
        messageInput = new EditBox(font, leftPos + 15, messagesBottom - 30, messagePanelWidth - 80, 24, Component.translatable("screen.simukraftextra.message_input"));
        messageInput.setMaxLength(100);
        messageInput.setBordered(true);
        addRenderableWidget(messageInput);

        sendMessageButton = Button.builder(Component.translatable("button.simukraftextra.send"), (btn) -> sendMessage())
                .bounds(leftPos + imageWidth - 80, messagesBottom - 30, 65, 24)
                .build();
        addRenderableWidget(sendMessageButton);

        SendMessagePacket.send(listing.listingId(), "", null);
    }

    private void buyItem() {
        String quantityStr = buyQuantityInput.getValue().trim();
        if (quantityStr.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.market.buy_quantity_required").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(quantityStr);
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.market.invalid_quantity").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (quantity <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.market.buy_quantity_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (quantity > listing.remainingQuantity()) {
            statusMessage = Component.translatable("message.simukraftextra.market.exceeds_stock").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        BuyItemPacket.send(listing.listingId(), quantity);
        statusMessage = Component.translatable("message.simukraftextra.market.buying").getString();
        statusColor = TEXT_COLOR;
    }

    private void buyAllItem() {
        if (listing.remainingQuantity() <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.market.no_stock").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        BuyItemPacket.send(listing.listingId(), listing.remainingQuantity());
        statusMessage = Component.translatable("message.simukraftextra.market.buying_all").getString();
        statusColor = TEXT_COLOR;
    }

    private void delistItem() {
        DelistItemPacket.send(listing.listingId());
        statusMessage = Component.translatable("message.simukraftextra.market.delisting").getString();
        statusColor = TEXT_COLOR;
    }

    private void restockItem() {
        String quantityStr = restockQuantityInput.getValue().trim();
        if (quantityStr.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.market.restock_quantity_required").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(quantityStr);
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.market.invalid_quantity").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (quantity <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.market.restock_quantity_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        RestockItemPacket.send(listing.listingId(), quantity);
        statusMessage = Component.translatable("message.simukraftextra.market.restocking").getString();
        statusColor = TEXT_COLOR;
    }

    private void sendMessage() {
        String content = messageInput.getValue().trim();
        if (content.isEmpty()) {
            return;
        }
        SendMessagePacket.send(listing.listingId(), content, null);
        messageInput.setValue("");
    }

    public void onMessagesResponse(MessagesResponsePacket packet) {
        if (packet.success()) {
            this.messages = packet.messages();
            messageScrollOffset = 0;
        }
    }

    public void onMarketResult(MarketResultPacket.ResultType resultType, boolean success, String message) {
        if (success) {
            statusMessage = message;
            statusColor = STATUS_SUCCESS;
            refreshListing();
        } else {
            statusMessage = message;
            statusColor = STATUS_ERROR;
        }
    }

    private void refreshListing() {
        GetMarketItemsPacket.send("");
    }

    public void updateListing(List<MarketItemsResponsePacket.ListingInfo> listings) {
        for (var info : listings) {
            if (info.listingId().equals(listing.listingId())) {
                this.listing = info;
                break;
            }
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;
        int centerX = leftPos + 200;

        drawRoundedRect(guiGraphics, leftPos, topPos, imageWidth, imageHeight, ROUND_RADIUS, BG_PRIMARY);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);

        int titleWidth = font.width(cachedTitleText);
        guiGraphics.drawString(font, cachedTitleText, centerX - titleWidth / 2, topPos + 16, TEXT_COLOR, false);

        if (listing.buyOrder()) {
            guiGraphics.fill(leftPos, topPos + 44, leftPos + 4, topPos + imageHeight, BUY_ORDER_BORDER_COLOR);
        }

        ItemStack itemStack = getItemStack(listing.itemKey());
        if (!itemStack.isEmpty()) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(centerX - 32, topPos + 60, 0);
            guiGraphics.pose().scale(1.5f, 1.5f, 1.5f);
            guiGraphics.renderItem(itemStack, -16, -16);
            guiGraphics.renderItemDecorations(font, itemStack, -16, -16);
            guiGraphics.pose().popPose();
        }

        String itemName = getItemDisplayName(listing.itemKey());
        guiGraphics.drawString(font, itemName, centerX - font.width(itemName) / 2, topPos + 125, ACCENT_COLOR, false);

        String typeStr = listing.buyOrder() ? cachedBuyOrderText : cachedSellOrderText;
        int typeColor = listing.buyOrder() ? BUY_ORDER_BORDER_COLOR : ACCENT_COLOR;
        guiGraphics.drawString(font, typeStr, centerX - font.width(typeStr) / 2, topPos + 105, typeColor, false);

        String playerName = listing.creatorPlayerName();
        if (playerName != null && !playerName.isEmpty()) {
            String ownerStr = Component.translatable("screen.simukraftextra.listing_owner", playerName).getString();
            guiGraphics.drawString(font, ownerStr, centerX - font.width(ownerStr) / 2, topPos + 165, TEXT_COLOR_DARK, false);
        }

        String priceStr = listing.pricePerUnit() + " 金币";
        guiGraphics.drawString(font, priceStr, centerX - font.width(priceStr) / 2, topPos + 185, TEXT_COLOR_DARK, false);

        String stockStr = "库存: " + listing.remainingQuantity() + "/" + listing.quantity();
        guiGraphics.drawString(font, stockStr, centerX - font.width(stockStr) / 2, topPos + 310, TEXT_COLOR_DARK, false);

        guiGraphics.drawString(font, cachedBuyQuantityLabelText, centerX - font.width(cachedBuyQuantityLabelText) / 2, topPos + 210, TEXT_COLOR_DARK, false);

        if (isOwnListing()) {
            guiGraphics.drawString(font, cachedRestockQuantityLabelText, centerX - font.width(cachedRestockQuantityLabelText) / 2, topPos + 260, TEXT_COLOR_DARK, false);
        }

        if (showInventory && isOwnListing()) {
            drawInventory(guiGraphics, mouseX, mouseY, leftPos);
        }

        if (!statusMessage.isEmpty()) {
            int msgWidth = font.width(statusMessage);
            int msgX = centerX - msgWidth / 2;
            int msgY = topPos + imageHeight - 70;
            
            drawRoundedRect(guiGraphics, msgX - 8, msgY - 4, msgWidth + 16, 20, 4, 0x88000000);
            guiGraphics.drawString(font, statusMessage, msgX, msgY, statusColor, false);
        }

        drawMessages(guiGraphics, leftPos);

        ItemStack hoveredStack = getItemStack(listing.itemKey());
        if (!hoveredStack.isEmpty()) {
            int itemX = centerX - 32;
            int itemY = topPos + 60;
            int itemSize = 24;
            if (mouseX >= itemX && mouseX <= itemX + itemSize
                    && mouseY >= itemY && mouseY <= itemY + itemSize) {
                guiGraphics.renderTooltip(font, hoveredStack, mouseX, mouseY);
            }
        }
    }

    private void drawInventory(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos) {
        int inventoryLeft = leftPos + 320;
        
        guiGraphics.drawString(font, cachedInventoryText, inventoryLeft, inventoryTop - 16, TEXT_COLOR_DARK, false);
        
        if (Minecraft.getInstance().player != null) {
            int inventoryRows = 4;
            int inventoryCols = 9;
            
            for (int row = 0; row < inventoryRows; row++) {
                for (int col = 0; col < inventoryCols; col++) {
                    int slotIndex = row * inventoryCols + col;
                    int x = inventoryLeft + col * INVENTORY_SLOT_SIZE;
                    int y = inventoryTop + row * INVENTORY_SLOT_SIZE;
                    
                    ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(slotIndex);
                    
                    boolean isMouseOver = mouseX >= x && mouseX <= x + INVENTORY_SLOT_SIZE
                            && mouseY >= y && mouseY <= y + INVENTORY_SLOT_SIZE;
                    
                    if (isMouseOver) {
                        guiGraphics.fill(x, y, x + INVENTORY_SLOT_SIZE, y + INVENTORY_SLOT_SIZE, 0x44FFFFFF);
                    }
                    
                    guiGraphics.renderOutline(x, y, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, BORDER_COLOR);
                    
                    if (!stack.isEmpty()) {
                        guiGraphics.renderItem(stack, x + 1, y + 1);
                        guiGraphics.renderItemDecorations(font, stack, x + 1, y + 1);
                    }
                }
            }
        }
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

    private ItemStack getItemStack(String itemKey) {
        ItemStack cached = itemStackCache.get(itemKey);
        if (cached != null) return cached;
        ItemStack stack = listing.itemStack() != null ? listing.itemStack() : ItemStack.EMPTY;
        itemStackCache.put(itemKey, stack);
        return stack;
    }

    private void drawRoundedRect(GuiGraphics guiGraphics, int x, int y, int width, int height, int radius, int color) {
        guiGraphics.fill(x + radius, y, x + width - radius, y + height, color);
        guiGraphics.fill(x, y + radius, x + width, y + height - radius, color);
        guiGraphics.fill(x, y + radius, x + radius, y + height - radius, color);
        guiGraphics.fill(x + width - radius, y + radius, x + width, y + height - radius, color);
    }

    private void drawMessages(GuiGraphics guiGraphics, int leftPos) {
        int messagesWidth = imageWidth - 30;
        int messagesHeight = messagesBottom - messagesTop - 35;

        drawRoundedRect(guiGraphics, leftPos + 15, messagesTop, messagesWidth, messagesHeight, 4, 0x442A4A6A);
        guiGraphics.renderOutline(leftPos + 15, messagesTop, messagesWidth, messagesHeight, BORDER_COLOR);

        guiGraphics.drawString(font, cachedMessagesText, leftPos + 20, messagesTop + 5, TEXT_COLOR_DARK, false);

        int y = messagesTop + 25;
        int lineHeight = 12;

        for (int i = messageScrollOffset; i < messages.size(); i++) {
            MessagesResponsePacket.MessageInfo msg = messages.get(i);
            
            String senderName = msg.senderName();
            int nameColor = isOwnListing() && msg.senderId().equals(listing.creatorPlayerId()) ? ACCENT_COLOR : TEXT_COLOR_DARK;
            
            guiGraphics.drawString(font, senderName + ":", leftPos + 20, y, nameColor, false);
            
            int contentX = leftPos + 20 + font.width(senderName + ": ") + 4;
            
            guiGraphics.drawString(font, msg.content(), contentX, y, TEXT_COLOR, false);
            y += lineHeight;
            
            y += 4;
            
            if (y > messagesTop + messagesHeight - 5) {
                break;
            }
        }

        if (messages.size() > 0 && messageScrollOffset > 0) {
            guiGraphics.drawString(font, "▲", leftPos + 15 + messagesWidth - 12, messagesTop + 5, TEXT_COLOR_DARK, false);
        }
        if (y > messagesTop + messagesHeight - 5) {
            guiGraphics.drawString(font, "▼", leftPos + 15 + messagesWidth - 12, messagesTop + messagesHeight - 17, TEXT_COLOR_DARK, false);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int leftPos = (this.width - imageWidth) / 2;
        int messagesWidth = imageWidth - 30;
        int messagesHeight = messagesBottom - messagesTop - 35;

        if (mouseX >= leftPos + 15 && mouseX <= leftPos + 15 + messagesWidth
                && mouseY >= messagesTop && mouseY <= messagesTop + messagesHeight) {
            if (deltaY < 0) {
                messageScrollOffset = Math.min(messageScrollOffset + 1, Math.max(0, messages.size() - 1));
            } else if (deltaY > 0) {
                messageScrollOffset = Math.max(messageScrollOffset - 1, 0);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        guiGraphics.fill(0, 0, this.width, this.height, 0x88000000);
    }
}
