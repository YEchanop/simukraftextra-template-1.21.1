package com.sim.u.kraft.economy.market;

import com.sim.u.kraft.extra.Config;
import com.sim.u.kraft.economy.market.network.AuctionListPacket;
import com.sim.u.kraft.economy.market.network.CreateAuctionPacket;
import com.sim.u.kraft.economy.market.network.GetAuctionsPacket;
import com.sim.u.kraft.economy.market.network.MarketResultPacket;
import com.sim.u.kraft.economy.market.network.PlaceBidPacket;
import com.sim.u.kraft.economy.market.network.SendMessagePacket;
import com.sim.u.kraft.economy.market.network.MessagesResponsePacket;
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

public class AuctionScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xFFA0B0C0;
    private static final int TEXT_COLOR_DISABLED = 0xFF607080;
    private static final int TEXT_COLOR_GREEN = 0xFF4CAF50;

    private static final int BG_PRIMARY = 0xFF1A1A2E;
    private static final int BG_CARD = 0xFF1E293B;
    private static final int BG_CARD_HOVER = 0xFF2D3A4F;

    private static final int HEADER_BG_TOP = 0xFF2A2A4E;
    private static final int HEADER_BG_BOTTOM = 0xFF1A1A2E;

    private static final int ACCENT_COLOR = 0xFF00D4FF;
    private static final int ACCENT_COLOR_DIM = 0xFF0099CC;

    private static final int BORDER_COLOR = 0xFF2A4A6A;

    private static final int STATUS_SUCCESS = 0xFF4CAF50;
    private static final int STATUS_ERROR = 0xFFFF5252;
    private static final int AUCTION_ACCENT = 0xFFFFB300;

    private static final int ROUND_RADIUS = 8;

    private enum View { LIST, DETAIL, CREATE }

    private final Screen parentScreen;

    private View currentView = View.LIST;

    private List<AuctionListPacket.AuctionInfo> auctions = new ArrayList<>();
    private AuctionListPacket.AuctionInfo selectedAuction = null;
    private double playerCityBalance = 0;

    private ItemStack selectedItem = ItemStack.EMPTY;
    private String selectedItemKey = "";

    private String statusMessage = "";
    private int statusColor = TEXT_COLOR;

    private int scrollOffset = 0;
    private boolean isDraggingScrollbar = false;
    private int listTop;
    private int listBottom;
    private int listHeight;

    private final int imageWidth = 700;
    private final int imageHeight = 550;

    // ======== FPS 优化：渲染缓存 ========
    private final Map<String, String> displayNameCache = new HashMap<>();
    private final Map<String, ItemStack> itemStackCache = new HashMap<>();
    private String cachedAuctionEndedText;
    private String cachedGameDayText;
    private String cachedGameHourText;
    private String cachedGameMinuteText;

    private Button backButton;
    private Button refreshButton;
    private Button createAuctionButton;

    private Button placeBidButton;
    private Button selectItemButton;
    private Button confirmCreateButton;
    private Button cancelCreateButton;

    private EditBox bidAmountInput;
    private EditBox quantityInput;
    private EditBox startPriceInput;
    private EditBox minBidIncrementInput;
    private EditBox durationHoursInput;

    private List<MessagesResponsePacket.MessageInfo> messages = new ArrayList<>();
    private EditBox messageInput;
    private Button sendMessageButton;
    private int messageScrollOffset = 0;

    public AuctionScreen(Screen parentScreen) {
        super(Component.translatable("screen.simukraftextra.auction"));
        this.parentScreen = parentScreen;
    }

    @Override
    protected void init() {
        super.init();
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        backButton = Button.builder(Component.translatable("button.simukraftextra.back"), btn -> onBack())
                .bounds(leftPos + 10, topPos + 32, 70, 22)
                .build();
        addRenderableWidget(backButton);

        listTop = topPos + 95;
        listBottom = topPos + imageHeight - 60;
        listHeight = listBottom - listTop;

        // FPS 优化：初始化翻译缓存
        cachedAuctionEndedText = Component.translatable("screen.simukraftextra.auction_ended").getString();
        cachedGameDayText = Component.translatable("screen.simukraftextra.auction_game_day").getString();
        cachedGameHourText = Component.translatable("screen.simukraftextra.auction_game_hour").getString();
        cachedGameMinuteText = Component.translatable("screen.simukraftextra.auction_game_minute").getString();
        displayNameCache.clear();
        itemStackCache.clear();

        switch (currentView) {
            case LIST -> initListView(leftPos, topPos);
            case DETAIL -> initDetailView(leftPos, topPos);
            case CREATE -> initCreateView(leftPos, topPos);
        }
    }

    private void initListView(int leftPos, int topPos) {
        refreshButton = Button.builder(Component.translatable("button.simukraftextra.refresh"), btn -> refreshAuctions())
                .bounds(leftPos + imageWidth - 90, topPos + 32, 80, 22)
                .build();
        addRenderableWidget(refreshButton);

        createAuctionButton = Button.builder(Component.translatable("button.simukraftextra.auction_create"), btn -> switchToCreateView())
                .bounds(leftPos + imageWidth / 2 - 70, topPos + imageHeight - 60, 140, 24)
                .build();
        addRenderableWidget(createAuctionButton);

        if (auctions.isEmpty()) {
            refreshAuctions();
        }
    }

    private void initDetailView(int leftPos, int topPos) {
        if (selectedAuction == null) {
            switchToListView();
            return;
        }

        int inputY = topPos + imageHeight - 90;

        if (isOwnListing()) {
            Button delistButton = Button.builder(Component.translatable("button.simukraftextra.delist"), btn -> delistAuction())
                    .bounds(leftPos + imageWidth / 2 - 60, inputY, 120, 22)
                    .build();
            addRenderableWidget(delistButton);
        } else {
            bidAmountInput = new EditBox(font, leftPos + 200, inputY, 160, 22, Component.translatable("screen.simukraftextra.auction_bid_amount"));
            bidAmountInput.setMaxLength(15);
            bidAmountInput.setBordered(true);
            double suggested = selectedAuction.currentHighestBid() + Config.AUCTION_DEFAULT_MIN_BID_INCREMENT.get();
            if (selectedAuction.currentHighestBid() <= 0) {
                suggested = selectedAuction.startPrice();
            }
            bidAmountInput.setValue(String.format("%.2f", suggested));
            addRenderableWidget(bidAmountInput);

            placeBidButton = Button.builder(Component.translatable("button.simukraftextra.auction_place_bid"), btn -> placeBid())
                    .bounds(leftPos + 380, inputY, 120, 22)
                    .build();
            addRenderableWidget(placeBidButton);
        }

        int messageY = topPos + imageHeight - 55;
        messageInput = new EditBox(font, leftPos + 15, messageY, imageWidth - 100, 22, Component.translatable("screen.simukraftextra.message_input"));
        messageInput.setMaxLength(100);
        messageInput.setBordered(true);
        addRenderableWidget(messageInput);

        sendMessageButton = Button.builder(Component.translatable("button.simukraftextra.send"), btn -> sendMessage())
                .bounds(leftPos + imageWidth - 80, messageY, 65, 22)
                .build();
        addRenderableWidget(sendMessageButton);

        messages.clear();
        SendMessagePacket.send(selectedAuction.listingId(), "", null);
    }

    private void initCreateView(int leftPos, int topPos) {
        int inputStartY = topPos + 200;
        int inputWidth = 160;
        int inputX = leftPos + 280;

        selectItemButton = Button.builder(Component.translatable("button.simukraftextra.auction_select_item"), btn -> openItemSelect())
                .bounds(inputX, topPos + 120, 160, 24)
                .build();
        addRenderableWidget(selectItemButton);

        quantityInput = new EditBox(font, inputX, inputStartY, inputWidth, 22, Component.translatable("screen.simukraftextra.quantity"));
        quantityInput.setMaxLength(10);
        quantityInput.setValue("1");
        quantityInput.setBordered(true);
        addRenderableWidget(quantityInput);

        startPriceInput = new EditBox(font, inputX, inputStartY + 35, inputWidth, 22, Component.translatable("screen.simukraftextra.auction_start_price"));
        startPriceInput.setMaxLength(15);
        startPriceInput.setValue("1.0");
        startPriceInput.setBordered(true);
        addRenderableWidget(startPriceInput);

        minBidIncrementInput = new EditBox(font, inputX, inputStartY + 70, inputWidth, 22, Component.translatable("screen.simukraftextra.auction_min_increment"));
        minBidIncrementInput.setMaxLength(15);
        minBidIncrementInput.setValue(String.format("%.1f", Config.AUCTION_DEFAULT_MIN_BID_INCREMENT.get()));
        minBidIncrementInput.setBordered(true);
        addRenderableWidget(minBidIncrementInput);

        durationHoursInput = new EditBox(font, inputX, inputStartY + 105, inputWidth, 22, Component.translatable("screen.simukraftextra.auction_duration"));
        durationHoursInput.setMaxLength(4);
        durationHoursInput.setValue(String.valueOf(Config.AUCTION_MIN_DURATION_HOURS.get()));
        durationHoursInput.setBordered(true);
        addRenderableWidget(durationHoursInput);

        confirmCreateButton = Button.builder(Component.translatable("button.simukraftextra.confirm"), btn -> createAuction())
                .bounds(leftPos + 200, topPos + imageHeight - 50, 120, 26)
                .build();
        confirmCreateButton.active = !selectedItem.isEmpty();
        addRenderableWidget(confirmCreateButton);

        cancelCreateButton = Button.builder(Component.translatable("button.simukraftextra.cancel"), btn -> switchToListView())
                .bounds(leftPos + 380, topPos + imageHeight - 50, 120, 26)
                .build();
        addRenderableWidget(cancelCreateButton);
    }

    private void onBack() {
        if (currentView == View.LIST) {
            if (parentScreen != null) {
                Minecraft.getInstance().setScreen(parentScreen);
            } else {
                Minecraft.getInstance().setScreen(null);
            }
        } else if (currentView == View.DETAIL) {
            switchToListView();
        } else if (currentView == View.CREATE) {
            switchToListView();
        }
    }

    private void switchToListView() {
        currentView = View.LIST;
        selectedAuction = null;
        statusMessage = "";
        rebuildWidgets();
        refreshAuctions();
    }

    private void switchToDetailView(AuctionListPacket.AuctionInfo info) {
        currentView = View.DETAIL;
        selectedAuction = info;
        statusMessage = "";
        rebuildWidgets();
    }

    private void switchToCreateView() {
        currentView = View.CREATE;
        selectedItem = ItemStack.EMPTY;
        selectedItemKey = "";
        statusMessage = "";
        rebuildWidgets();
    }

    private void refreshAuctions() {
        GetAuctionsPacket.send();
        statusMessage = Component.translatable("message.simukraftextra.auction.loading").getString();
        statusColor = TEXT_COLOR;
    }

    private void openItemSelect() {
        Minecraft.getInstance().setScreen(new ItemSelectScreen(new ItemSelectScreen.ItemSelectCallback() {
            @Override
            public void onItemSelected(ItemStack item, int quantity, double pricePerUnit) {
                selectedItem = item.copy();
                selectedItemKey = BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
                if (quantity > 0) quantityInput.setValue(String.valueOf(quantity));
                if (pricePerUnit > 0) startPriceInput.setValue(String.format("%.2f", pricePerUnit));
                if (confirmCreateButton != null) {
                    confirmCreateButton.active = true;
                }
                Minecraft.getInstance().setScreen(AuctionScreen.this);
            }

            @Override
            public void onCreateBuyOrder(ItemStack item, int quantity, double pricePerUnit) {
                onItemSelected(item, quantity, pricePerUnit);
            }

            @Override
            public void onSellItem(ItemStack item, int quantity, double pricePerUnit) {
                onItemSelected(item, quantity, pricePerUnit);
            }

            @Override
            public void onCancel() {
                Minecraft.getInstance().setScreen(AuctionScreen.this);
            }
        }));
    }

    private boolean isOwnListing() {
        if (selectedAuction == null) return false;
        var player = Minecraft.getInstance().player;
        return player != null && selectedAuction.creatorPlayerId() != null
                && selectedAuction.creatorPlayerId().equals(player.getUUID());
    }

    private void delistAuction() {
        if (selectedAuction == null) {
            statusMessage = Component.translatable("message.simukraftextra.auction.no_selection").getString();
            statusColor = STATUS_ERROR;
            return;
        }
        com.sim.u.kraft.economy.market.network.DelistItemPacket.send(selectedAuction.listingId());
        statusMessage = Component.translatable("message.simukraftextra.market.delisting").getString();
        statusColor = TEXT_COLOR;
    }

    private void sendMessage() {
        if (selectedAuction == null) return;
        String content = messageInput.getValue().trim();
        if (content.isEmpty()) return;
        SendMessagePacket.send(selectedAuction.listingId(), content, null);
        messageInput.setValue("");
    }

    public void onMessagesResponse(MessagesResponsePacket packet) {
        if (packet.success()) {
            this.messages = packet.messages();
            messageScrollOffset = 0;
        }
    }

    private void placeBid() {
        if (selectedAuction == null) {
            statusMessage = Component.translatable("message.simukraftextra.auction.no_selection").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        String bidStr = bidAmountInput.getValue().trim();
        if (bidStr.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.auction.bid_required").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        double bidAmount;
        try {
            bidAmount = Double.parseDouble(bidStr);
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.auction.invalid_amount").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (bidAmount <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.auction.amount_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        double minRequired = selectedAuction.currentHighestBid() + Config.AUCTION_DEFAULT_MIN_BID_INCREMENT.get();
        if (selectedAuction.currentHighestBid() <= 0) {
            minRequired = selectedAuction.startPrice();
        }
        if (bidAmount < minRequired) {
            statusMessage = Component.translatable("message.simukraftextra.auction.bid_too_low", minRequired).getString();
            statusColor = STATUS_ERROR;
            return;
        }

        PlaceBidPacket.send(selectedAuction.listingId(), bidAmount);
        statusMessage = Component.translatable("message.simukraftextra.auction.bidding").getString();
        statusColor = TEXT_COLOR;
    }

    private void createAuction() {
        if (selectedItem.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.auction.no_item_selected").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(quantityInput.getValue().trim());
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.market.invalid_quantity").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (quantity <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.market.quantity_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        double startPrice;
        try {
            startPrice = Double.parseDouble(startPriceInput.getValue().trim());
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.auction.invalid_start_price").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (startPrice <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.auction.start_price_positive").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        double minBidIncrement;
        try {
            minBidIncrement = Double.parseDouble(minBidIncrementInput.getValue().trim());
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.auction.invalid_increment").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        if (minBidIncrement < 0) {
            statusMessage = Component.translatable("message.simukraftextra.auction.increment_negative").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        int durationHours;
        try {
            durationHours = Integer.parseInt(durationHoursInput.getValue().trim());
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.auction.invalid_duration").getString();
            statusColor = STATUS_ERROR;
            return;
        }

        int minDuration = Config.AUCTION_MIN_DURATION_HOURS.get();
        int maxDuration = Config.AUCTION_MAX_DURATION_HOURS.get();
        if (durationHours < minDuration || durationHours > maxDuration) {
            statusMessage = Component.translatable("message.simukraftextra.auction.duration_range", minDuration, maxDuration).getString();
            statusColor = STATUS_ERROR;
            return;
        }

        long endTime = System.currentTimeMillis() + (long) durationHours * 60 * 60 * 1000;

        CreateAuctionPacket.send(selectedItemKey, quantity, startPrice, minBidIncrement, endTime);
        statusMessage = Component.translatable("message.simukraftextra.auction.creating").getString();
        statusColor = TEXT_COLOR;
    }

    public void updateAuctions(List<AuctionListPacket.AuctionInfo> auctions, double playerCityBalance) {
        this.auctions = new ArrayList<>(auctions);
        this.playerCityBalance = playerCityBalance;
        this.scrollOffset = 0;

        if (currentView == View.DETAIL && selectedAuction != null) {
            boolean found = false;
            for (AuctionListPacket.AuctionInfo info : auctions) {
                if (info.listingId().equals(selectedAuction.listingId())) {
                    selectedAuction = info;
                    found = true;
                    break;
                }
            }
            if (!found) {
                switchToListView();
                return;
            }
        }

        if (currentView == View.LIST) {
            statusMessage = Component.translatable("message.simukraftextra.auction.count", auctions.size()).getString();
            statusColor = TEXT_COLOR;
        }
    }

    public void onMarketResult(MarketResultPacket.ResultType resultType, boolean success, String message) {
        if (success) {
            statusMessage = message != null && !message.isEmpty() ? message : Component.translatable("message.simukraftextra.market.delist_success").getString();
            statusColor = STATUS_SUCCESS;
            if (resultType == MarketResultPacket.ResultType.DELIST) {
                refreshAuctions();
            }
        } else {
            statusMessage = message;
            statusColor = STATUS_ERROR;
        }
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

        if (currentView == View.DETAIL && selectedAuction != null && selectedAuction.listingId().equals(listingId)) {
            switchToListView();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        if (currentView == View.LIST) {
            int leftPos = (this.width - imageWidth) / 2;
            if (mouseX >= leftPos + 10 && mouseX <= leftPos + imageWidth - 10
                    && mouseY >= listTop && mouseY <= listBottom) {
                int rowHeight = 56;
                int maxScroll = Math.max(0, auctions.size() * rowHeight - listHeight);
                scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - deltaY * rowHeight));
                return true;
            }
        } else if (currentView == View.DETAIL) {
            int leftPos = (this.width - imageWidth) / 2;
            int topPos = (this.height - imageHeight) / 2;
            int messagesTop = topPos + 260;
            int messagesBottom = topPos + imageHeight - 65;
            int messagesWidth = imageWidth - 30;

            if (mouseX >= leftPos + 15 && mouseX <= leftPos + 15 + messagesWidth
                    && mouseY >= messagesTop && mouseY <= messagesBottom) {
                if (deltaY < 0) {
                    messageScrollOffset = Math.min(messageScrollOffset + 1, Math.max(0, messages.size() - 1));
                } else if (deltaY > 0) {
                    messageScrollOffset = Math.max(messageScrollOffset - 1, 0);
                }
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && currentView == View.LIST) {
            int leftPos = (this.width - imageWidth) / 2;
            int rowHeight = 56;
            int rowStart = scrollOffset / rowHeight;
            int visibleRows = listHeight / rowHeight + 1;

            for (int i = 0; i < visibleRows; i++) {
                int index = rowStart + i;
                if (index >= auctions.size()) break;

                int rowY = listTop + (i * rowHeight) - (scrollOffset % rowHeight);
                if (rowY + rowHeight > listBottom) break;

                if (mouseY >= rowY && mouseY <= rowY + rowHeight
                        && mouseX >= leftPos + 10 && mouseX <= leftPos + imageWidth - 10) {
                    switchToDetailView(auctions.get(index));
                    return true;
                }
            }

            int scrollbarX = leftPos + imageWidth - 12;
            int totalHeight = auctions.size() * rowHeight;
            if (totalHeight > listHeight) {
                if (mouseX >= scrollbarX - 2 && mouseX <= scrollbarX + 8
                        && mouseY >= listTop && mouseY <= listBottom) {
                    isDraggingScrollbar = true;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        isDraggingScrollbar = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && isDraggingScrollbar && currentView == View.LIST) {
            int rowHeight = 56;
            int totalHeight = auctions.size() * rowHeight;
            if (totalHeight > listHeight) {
                int scrollbarHeight = Math.max(20, (int) ((float) listHeight / totalHeight * listHeight));
                float scrollPercent = (float) (mouseY - listTop - scrollbarHeight / 2.0f) / (listHeight - scrollbarHeight);
                scrollPercent = Math.max(0, Math.min(1, scrollPercent));
                int maxScroll = totalHeight - listHeight;
                scrollOffset = (int) (scrollPercent * maxScroll);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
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
        try {
            String[] parts = itemKey.split(":");
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(parts[0], parts.length > 1 ? parts[1] : "");
            Item item = BuiltInRegistries.ITEM.get(loc);
            ItemStack stack = new ItemStack(item);
            itemStackCache.put(itemKey, stack);
            return stack;
        } catch (Exception e) {
            itemStackCache.put(itemKey, ItemStack.EMPTY);
            return ItemStack.EMPTY;
        }
    }

    private String formatRemainingTime(long endTime) {
        long remainingReal = endTime - System.currentTimeMillis();
        if (remainingReal <= 0) return cachedAuctionEndedText;

        long remainingTicks = remainingReal / 50;

        long gameDays = remainingTicks / 24000;
        long gameHours = (remainingTicks % 24000) / 1000;
        long gameMinutes = (remainingTicks % 1000) / 16;

        if (gameDays > 0) {
            return gameDays + cachedGameDayText + gameHours + cachedGameHourText;
        }
        if (gameHours > 0) {
            return gameHours + cachedGameHourText + gameMinutes + cachedGameMinuteText;
        }
        return gameMinutes + cachedGameMinuteText;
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

        Component title;
        switch (currentView) {
            case DETAIL -> title = Component.translatable("screen.simukraftextra.auction_detail");
            case CREATE -> title = Component.translatable("screen.simukraftextra.auction_create_title");
            default -> title = Component.translatable("screen.simukraftextra.auction");
        }
        int titleWidth = font.width(title);
        guiGraphics.drawString(font, title, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 16, TEXT_COLOR, false);

        String balanceStr = Component.translatable("screen.simukraftextra.auction_player_balance", String.format("%.2f", playerCityBalance)).getString();
        int balanceWidth = font.width(balanceStr);
        guiGraphics.drawString(font, balanceStr, leftPos + imageWidth / 2 - balanceWidth / 2, topPos + 32, TEXT_COLOR_GREEN, false);

        switch (currentView) {
            case LIST -> renderListView(guiGraphics, mouseX, mouseY, leftPos, topPos);
            case DETAIL -> renderDetailView(guiGraphics, mouseX, mouseY, leftPos, topPos);
            case CREATE -> renderCreateView(guiGraphics, mouseX, mouseY, leftPos, topPos);
        }

        if (!statusMessage.isEmpty()) {
            int msgWidth = font.width(statusMessage);
            int msgX = leftPos + imageWidth / 2 - msgWidth / 2;
            int msgY = topPos + imageHeight - 22;

            drawRoundedRect(guiGraphics, msgX - 8, msgY - 4, msgWidth + 16, 18, 4, 0x88000000);
            guiGraphics.drawString(font, statusMessage, msgX, msgY, statusColor, false);
        }

        if (currentView == View.LIST) {
            ItemStack hovered = getHoveredListItem(mouseX, mouseY, leftPos);
            if (hovered != null && !hovered.isEmpty()) {
                guiGraphics.renderTooltip(font, hovered, mouseX, mouseY);
            }
        } else if (currentView == View.DETAIL && selectedAuction != null) {
            ItemStack detailStack = getItemStack(selectedAuction.itemKey());
            if (!detailStack.isEmpty()) {
                int itemX = leftPos + 80;
                int itemY = topPos + 70;
                if (mouseX >= itemX && mouseX <= itemX + 32
                        && mouseY >= itemY && mouseY <= itemY + 32) {
                    guiGraphics.renderTooltip(font, detailStack, mouseX, mouseY);
                }
            }
        } else if (currentView == View.CREATE && !selectedItem.isEmpty()) {
            int itemX = leftPos + 80;
            int itemY = topPos + 120;
            if (mouseX >= itemX && mouseX <= itemX + 32
                    && mouseY >= itemY && mouseY <= itemY + 32) {
                guiGraphics.renderTooltip(font, selectedItem, mouseX, mouseY);
            }
        }
    }

    private void renderListView(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        int rowHeight = 56;
        int rowStart = scrollOffset / rowHeight;
        int visibleRows = listHeight / rowHeight + 1;
        int rowX = leftPos + 10;
        int rowWidth = imageWidth - 30;

        for (int i = 0; i < visibleRows; i++) {
            int index = rowStart + i;
            if (index >= auctions.size()) break;

            int rowY = listTop + (i * rowHeight) - (scrollOffset % rowHeight);
            if (rowY + rowHeight > listBottom) break;

            AuctionListPacket.AuctionInfo info = auctions.get(index);

            boolean isMouseOver = mouseX >= rowX && mouseX <= rowX + rowWidth
                    && mouseY >= rowY && mouseY <= rowY + rowHeight - 4;
            int bgColor = isMouseOver ? BG_CARD_HOVER : BG_CARD;

            drawRoundedRect(guiGraphics, rowX, rowY, rowWidth, rowHeight - 6, 4, bgColor);
            if (isMouseOver) {
                guiGraphics.renderOutline(rowX, rowY, rowWidth, rowHeight - 6, ACCENT_COLOR_DIM);
            }

            ItemStack itemStack = getItemStack(info.itemKey());
            if (!itemStack.isEmpty()) {
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(rowX + 10, rowY + 12, 0);
                guiGraphics.pose().scale(1.1f, 1.1f, 1.1f);
                guiGraphics.renderItem(itemStack, -8, -8);
                guiGraphics.renderItemDecorations(font, itemStack, -8, -8);
                guiGraphics.pose().popPose();
            }

            String itemName = getItemDisplayName(info.itemKey());
            if (itemName.length() > 22) {
                itemName = itemName.substring(0, 19) + "...";
            }
            guiGraphics.drawString(font, itemName, rowX + 40, rowY + 8, TEXT_COLOR, false);

            String quantityStr = Component.translatable("screen.simukraftextra.auction_quantity_label", info.quantity()).getString();
            guiGraphics.drawString(font, quantityStr, rowX + 40, rowY + 24, TEXT_COLOR_DARK, false);

            String sellerStr = "";
            if (!info.creatorPlayerName().isEmpty()) {
                sellerStr = Component.translatable("screen.simukraftextra.auction_seller_label", info.creatorPlayerName()).getString();
            } else {
                sellerStr = Component.translatable("screen.simukraftextra.auction_seller_city", info.sellerCityName()).getString();
            }
            guiGraphics.drawString(font, sellerStr, rowX + 40, rowY + 38, TEXT_COLOR_DARK, false);

            String balanceStr = Component.translatable("screen.simukraftextra.auction_city_balance", String.format("%.2f", info.sellerCityBalance())).getString();
            guiGraphics.drawString(font, balanceStr, rowX + 40, rowY + 50, TEXT_COLOR_GREEN, false);

            String bidLabel = Component.translatable("screen.simukraftextra.auction_current_bid_label").getString();
            guiGraphics.drawString(font, bidLabel, rowX + 340, rowY + 8, TEXT_COLOR_DARK, false);

            String bidStr = (info.currentHighestBid() > 0 ? info.currentHighestBid() : info.startPrice()) + " 金币";
            guiGraphics.drawString(font, bidStr, rowX + 340, rowY + 22, AUCTION_ACCENT, false);

            String startPriceStr = Component.translatable("screen.simukraftextra.auction_start_price", String.format("%.2f", info.startPrice())).getString();
            guiGraphics.drawString(font, startPriceStr, rowX + 340, rowY + 38, TEXT_COLOR_DARK, false);

            String timeLabel = Component.translatable("screen.simukraftextra.auction_remaining_label").getString();
            guiGraphics.drawString(font, timeLabel, rowX + 500, rowY + 8, TEXT_COLOR_DARK, false);

            String timeStr = formatRemainingTime(info.endTime());
            int timeColor = (info.endTime() - System.currentTimeMillis()) < 60 * 60 * 1000 ? STATUS_ERROR : TEXT_COLOR;
            guiGraphics.drawString(font, timeStr, rowX + 500, rowY + 22, timeColor, false);
        }

        int totalHeight = auctions.size() * rowHeight;
        if (totalHeight > listHeight) {
            int scrollbarWidth = 6;
            int scrollbarX = leftPos + imageWidth - 12;
            int scrollbarHeight = Math.max(20, (int) ((float) listHeight / totalHeight * listHeight));
            int scrollbarY = listTop + (int) ((float) scrollOffset / (totalHeight - listHeight) * (listHeight - scrollbarHeight));

            drawRoundedRect(guiGraphics, scrollbarX - 2, listTop, scrollbarWidth + 4, listHeight, 3, 0xFF2A2A4A);
            drawRoundedRect(guiGraphics, scrollbarX, scrollbarY, scrollbarWidth, scrollbarHeight, 3, ACCENT_COLOR);
        }

        if (auctions.isEmpty()) {
            Component emptyText = Component.translatable("message.simukraftextra.auction.no_auctions");
            guiGraphics.drawString(font, emptyText, leftPos + imageWidth / 2 - font.width(emptyText) / 2, listTop + listHeight / 2 - 8, TEXT_COLOR_DARK, false);
        }
    }

    private void renderDetailView(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        if (selectedAuction == null) return;

        ItemStack itemStack = getItemStack(selectedAuction.itemKey());
        if (!itemStack.isEmpty()) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(leftPos + 80, topPos + 70, 0);
            guiGraphics.pose().scale(1.5f, 1.5f, 1.5f);
            guiGraphics.renderItem(itemStack, -16, -16);
            guiGraphics.renderItemDecorations(font, itemStack, -16, -16);
            guiGraphics.pose().popPose();
        }

        String itemName = getItemDisplayName(selectedAuction.itemKey());
        guiGraphics.drawString(font, itemName, leftPos + 130, topPos + 75, ACCENT_COLOR, false);

        Component auctionLabel = Component.translatable("screen.simukraftextra.auction_detail_label");
        guiGraphics.drawString(font, auctionLabel, leftPos + 130, topPos + 95, AUCTION_ACCENT, false);

        int infoY = topPos + 140;
        int labelX = leftPos + 80;
        int valueX = leftPos + 240;

        drawDetailRow(guiGraphics, labelX, infoY, valueX, "screen.simukraftextra.auction_quantity_label2", String.valueOf(selectedAuction.quantity()));
        drawDetailRow(guiGraphics, labelX, infoY + 25, valueX, "screen.simukraftextra.auction_start_price_label", selectedAuction.startPrice() + " 金币");
        drawDetailRow(guiGraphics, labelX, infoY + 50, valueX, "screen.simukraftextra.auction_current_bid_label2",
                (selectedAuction.currentHighestBid() > 0 ? selectedAuction.currentHighestBid() : selectedAuction.startPrice()) + " 金币");
        drawDetailRow(guiGraphics, labelX, infoY + 75, valueX, "screen.simukraftextra.auction_end_time_label", formatRemainingTime(selectedAuction.endTime()));
        drawDetailRow(guiGraphics, labelX, infoY + 100, valueX, "screen.simukraftextra.auction_seller_label2", selectedAuction.sellerCityName());
        
        if (!selectedAuction.highestBidderName().isEmpty()) {
            drawDetailRow(guiGraphics, labelX, infoY + 125, valueX, "screen.simukraftextra.auction_highest_bidder", selectedAuction.highestBidderName());
        }
        drawDetailRow(guiGraphics, labelX, infoY + 150, valueX, "screen.simukraftextra.auction_bidder_count", selectedAuction.bidderCount() + " 人");
        drawDetailRow(guiGraphics, labelX, infoY + 175, valueX, "screen.simukraftextra.auction_total_bids", String.format("%.2f", selectedAuction.totalBidAmount()) + " 金币");

        Component bidHint = Component.translatable("screen.simukraftextra.auction_bid_hint");
        guiGraphics.drawString(font, bidHint, leftPos + 200, topPos + imageHeight - 115, TEXT_COLOR_DARK, false);

        if (isOwnListing()) {
            Component ownHint = Component.translatable("message.simukraftextra.auction.own_listing");
            guiGraphics.drawString(font, ownHint, leftPos + 200, topPos + imageHeight - 130, STATUS_ERROR, false);
        }

        drawMessages(guiGraphics, leftPos, topPos);
    }

    private void drawMessages(GuiGraphics guiGraphics, int leftPos, int topPos) {
        int messagesTop = topPos + 260;
        int messagesBottom = topPos + imageHeight - 65;
        int messagesWidth = imageWidth - 30;
        int messagesHeight = messagesBottom - messagesTop;

        drawRoundedRect(guiGraphics, leftPos + 15, messagesTop, messagesWidth, messagesHeight, 4, 0x442A4A6A);
        guiGraphics.renderOutline(leftPos + 15, messagesTop, messagesWidth, messagesHeight, BORDER_COLOR);

        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.messages"), leftPos + 20, messagesTop + 5, TEXT_COLOR_DARK, false);

        int y = messagesTop + 25;
        int lineHeight = 12;

        for (int i = messageScrollOffset; i < messages.size(); i++) {
            MessagesResponsePacket.MessageInfo msg = messages.get(i);
            
            String senderName = msg.senderName();
            int nameColor = isOwnListing() && msg.senderId().equals(selectedAuction.creatorPlayerId()) ? ACCENT_COLOR : TEXT_COLOR_DARK;
            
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

    private void drawDetailRow(GuiGraphics guiGraphics, int labelX, int y, int valueX, String labelKey, String value) {
        Component label = Component.translatable(labelKey);
        guiGraphics.drawString(font, label, labelX, y, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, value, valueX, y, TEXT_COLOR, false);
    }

    private void renderCreateView(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        if (!selectedItem.isEmpty()) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(leftPos + 80, topPos + 120, 0);
            guiGraphics.pose().scale(1.5f, 1.5f, 1.5f);
            guiGraphics.renderItem(selectedItem, -16, -16);
            guiGraphics.renderItemDecorations(font, selectedItem, -16, -16);
            guiGraphics.pose().popPose();

            String itemName = selectedItem.getDisplayName().getString();
            if (itemName.length() > 22) {
                itemName = itemName.substring(0, 19) + "...";
            }
            guiGraphics.drawString(font, itemName, leftPos + 130, topPos + 125, ACCENT_COLOR, false);
        } else {
            Component hint = Component.translatable("message.simukraftextra.auction.no_item_selected");
            guiGraphics.drawString(font, hint, leftPos + 80, topPos + 125, TEXT_COLOR_DISABLED, false);
        }

        int labelX = leftPos + 120;
        int inputStartY = topPos + 200;

        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.quantity_label"), labelX, inputStartY + 6, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.auction_start_price"), labelX, inputStartY + 41, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.auction_min_increment"), labelX, inputStartY + 76, TEXT_COLOR_DARK, false);
        guiGraphics.drawString(font, Component.translatable("screen.simukraftextra.auction_duration"), labelX, inputStartY + 111, TEXT_COLOR_DARK, false);

        int minDuration = Config.AUCTION_MIN_DURATION_HOURS.get();
        int maxDuration = Config.AUCTION_MAX_DURATION_HOURS.get();
        Component rangeHint = Component.translatable("screen.simukraftextra.auction_duration_range", minDuration, maxDuration);
        guiGraphics.drawString(font, rangeHint, leftPos + 450, inputStartY + 111, TEXT_COLOR_DISABLED, false);
    }

    private ItemStack getHoveredListItem(int mouseX, int mouseY, int leftPos) {
        int rowHeight = 56;
        int rowStart = scrollOffset / rowHeight;
        int visibleRows = listHeight / rowHeight + 1;
        int rowX = leftPos + 10;

        for (int i = 0; i < visibleRows; i++) {
            int index = rowStart + i;
            if (index >= auctions.size()) break;

            int rowY = listTop + (i * rowHeight) - (scrollOffset % rowHeight);
            if (rowY + rowHeight > listBottom) break;

            int itemX = rowX + 10;
            int itemY = rowY + 12;
            if (mouseX >= itemX && mouseX <= itemX + 20
                    && mouseY >= itemY && mouseY <= itemY + 20) {
                return getItemStack(auctions.get(index).itemKey());
            }
        }
        return null;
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
