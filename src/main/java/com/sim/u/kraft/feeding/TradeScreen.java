package com.sim.u.kraft.feeding;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

import com.sim.u.kraft.feeding.network.TradeRequestNotificationPacket;
import com.sim.u.kraft.feeding.network.TradeAcceptPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TradeScreen extends Screen {
    
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xAAAAAA;
    private static final int BG_DARK = 0xFF1A1A2E;
    private static final int BG_DARKER = 0xFF16213E;
    private static final int HEADER_BG = 0xFF0F3460;
    private static final int BORDER_COLOR = 0xFF3A6AAA;
    private static final int STATUS_SUCCESS = 0xFF4CAF50;
    private static final int STATUS_ERROR = 0xFFFF4444;
    private static final int SLOT_BORDER = 0xFF666666;
    private static final int SLOT_BORDER_HOVER = 0xFFAAAAAA;
    private static final int INVENTORY_SLOT_SIZE = 18;
    
    private Button backButton;
    private Button generateCodeButton;
    private Button confirmButton;
    
    private EditBox amountInput;
    private EditBox verificationCodeInput;
    
    private List<OnlinePlayersResponsePacket.PlayerInfo> playerList = new ArrayList<>();
    private OnlinePlayersResponsePacket.PlayerInfo selectedPlayer = null;
    
    private ItemStack tradeItem = ItemStack.EMPTY;
    
    private Component statusMessage = Component.empty();
    private int statusColor = TEXT_COLOR;
    
    private String receivedVerificationCode = "";
    private boolean isGeneratingCode = false;
    private boolean isConfirming = false;
    
    private static TradeRequestNotificationPacket pendingTradeRequest = null;
    
    private boolean hasPendingTradeRequest = false;
    private UUID pendingSellerUuid = null;
    private ItemStack pendingItemStack = ItemStack.EMPTY;
    
    private Button acceptButton;
    
    private int scrollOffset = 0;
    private int listTop;
    private int listBottom;
    private int listWidth;
    private int listHeight;
    
    private int imageWidth = 560;
    private int imageHeight = 560;
    
    private int slotX;
    private int slotY;
    private int slotSize = 48;
    
    private int inventoryTop;
    
    private String cachedTitleText;
    private String cachedTradeAmountLabelText;
    private String cachedVerificationCodeLabelText;
    private String cachedSelectPlayerHintText;
    private String cachedSelectItemHintText;
    private String cachedTradeItemLabelText;
    private String cachedInventoryText;
    private String cachedNoPlayersText;
    
    public TradeScreen() {
        super(Component.translatable("screen.simukraftextra.trade"));
    }
    
    @Override
    protected void init() {
        super.init();
        
        cachedTitleText = Component.translatable("screen.simukraftextra.trade").getString();
        cachedTradeAmountLabelText = Component.translatable("screen.simukraftextra.trade_amount_label").getString();
        cachedVerificationCodeLabelText = Component.translatable("screen.simukraftextra.verification_code_label").getString();
        cachedSelectPlayerHintText = Component.translatable("message.simukraftextra.trade.select_player_hint").getString();
        cachedSelectItemHintText = Component.translatable("message.simukraftextra.trade.select_item_hint").getString();
        cachedTradeItemLabelText = Component.translatable("screen.simukraftextra.trade_item_label").getString();
        cachedInventoryText = Component.translatable("message.simukraftextra.market.inventory").getString();
        cachedNoPlayersText = Component.translatable("message.simukraftextra.trade.no_players").getString();
        
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;
        
        backButton = Button.builder(Component.translatable("button.simukraftextra.back"), (btn) -> openEconomyScreen())
                .bounds(leftPos, topPos + 40, 80, 24).build();
        addRenderableWidget(backButton);
        
        amountInput = new EditBox(font, leftPos + 10, topPos + imageHeight - 160, 180, 20, Component.translatable("screen.simukraftextra.amount"));
        amountInput.setMaxLength(20);
        addRenderableWidget(amountInput);
        
        verificationCodeInput = new EditBox(font, leftPos + 10, topPos + imageHeight - 110, 180, 20, Component.translatable("screen.simukraftextra.verification_code"));
        verificationCodeInput.setMaxLength(6);
        verificationCodeInput.setEditable(false);
        addRenderableWidget(verificationCodeInput);
        
        generateCodeButton = Button.builder(Component.translatable("button.simukraftextra.generate_code"), (btn) -> generateVerificationCode())
                .bounds(leftPos + 200, topPos + imageHeight - 160, 130, 24).build();
        addRenderableWidget(generateCodeButton);
        
        confirmButton = Button.builder(Component.translatable("button.simukraftextra.confirm_trade"), (btn) -> confirmTrade())
                .bounds(leftPos + 200, topPos + imageHeight - 110, 130, 24).build();
        confirmButton.active = false;
        addRenderableWidget(confirmButton);
        
        acceptButton = Button.builder(Component.translatable("button.simukraftextra.accept_trade"), (btn) -> acceptTradeRequest())
                .bounds(leftPos + 200, topPos + imageHeight - 140, 130, 24).build();
        acceptButton.active = false;
        addRenderableWidget(acceptButton);
        
        listTop = topPos + 54;
        listBottom = topPos + imageHeight - 240;
        listWidth = imageWidth - 160;
        listHeight = listBottom - listTop;
        
        slotX = leftPos + imageWidth - 80;
        slotY = topPos + imageHeight - 200;
        
        inventoryTop = topPos + imageHeight - 115;
        
        refreshPlayerList();
        
        if (pendingTradeRequest != null) {
            hasPendingTradeRequest = true;
            pendingSellerUuid = pendingTradeRequest.sellerUuid();
            pendingItemStack = pendingTradeRequest.itemStack();
            acceptButton.active = true;
            amountInput.setValue("");
            amountInput.setEditable(true);
            statusMessage = Component.translatable("message.simukraftextra.trade.enter_price", pendingTradeRequest.sellerName());
            statusColor = STATUS_SUCCESS;
        }
    }
    
    private void refreshPlayerList() {
        GetOnlinePlayersPacket.send();
        statusMessage = Component.translatable("message.simukraftextra.trade.loading_players");
        statusColor = TEXT_COLOR;
    }
    
    public void updatePlayerList(List<OnlinePlayersResponsePacket.PlayerInfo> players) {
        this.playerList = new ArrayList<>(players);
        this.scrollOffset = 0;
        this.selectedPlayer = null;
        statusMessage = Component.translatable("message.simukraftextra.trade.player_count", players.size());
        statusColor = TEXT_COLOR;
        verificationCodeInput.setEditable(false);
        verificationCodeInput.setValue("");
        receivedVerificationCode = "";
        confirmButton.active = false;
    }
    
    private void openEconomyScreen() {
        Minecraft.getInstance().setScreen(new EconomyScreen());
    }
    
    private void generateVerificationCode() {
        if (isGeneratingCode) return;
        
        if (selectedPlayer == null) {
            statusMessage = Component.translatable("message.simukraftextra.trade.select_player");
            statusColor = STATUS_ERROR;
            return;
        }
        
        if (tradeItem.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.trade.select_item");
            statusColor = STATUS_ERROR;
            return;
        }
        
        String amountStr = amountInput.getValue().trim();
        if (amountStr.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.trade.amount_required");
            statusColor = STATUS_ERROR;
            return;
        }
        
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.trade.invalid_amount");
            statusColor = STATUS_ERROR;
            return;
        }
        
        if (amount <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.trade.amount_positive");
            statusColor = STATUS_ERROR;
            return;
        }
        
        isGeneratingCode = true;
        generateCodeButton.active = false;
        statusMessage = Component.translatable("message.simukraftextra.trade.generating_code");
        statusColor = TEXT_COLOR;
        
        TradeItemsRequestPacket.send(selectedPlayer.uuid(), amount, tradeItem);
    }
    
    private void confirmTrade() {
        if (isConfirming) return;
        if (selectedPlayer == null) return;
        if (tradeItem.isEmpty()) return;
        
        String amountStr = amountInput.getValue().trim();
        String inputCode = verificationCodeInput.getValue().trim();
        
        if (inputCode.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.trade.code_required");
            statusColor = STATUS_ERROR;
            return;
        }
        
        if (!inputCode.equals(receivedVerificationCode)) {
            statusMessage = Component.translatable("message.simukraftextra.trade.code_error");
            statusColor = STATUS_ERROR;
            return;
        }
        
        double amount = Double.parseDouble(amountStr);
        
        isConfirming = true;
        confirmButton.active = false;
        statusMessage = Component.translatable("message.simukraftextra.trade.processing");
        statusColor = TEXT_COLOR;
        
        TradeItemsConfirmPacket.send(selectedPlayer.uuid(), amount, tradeItem, inputCode);
    }
    
    public void onVerificationCodeReceived(String verificationCode, boolean success) {
        isGeneratingCode = false;
        generateCodeButton.active = true;
        
        if (success && verificationCode != null) {
            this.receivedVerificationCode = verificationCode;
            verificationCodeInput.setEditable(true);
            verificationCodeInput.setValue("");
            confirmButton.active = true;
            statusMessage = Component.translatable("message.simukraftextra.trade.code_display", verificationCode);
            statusColor = STATUS_SUCCESS;
        } else {
            statusMessage = Component.translatable("message.simukraftextra.trade.code_failed");
            statusColor = STATUS_ERROR;
            verificationCodeInput.setEditable(false);
            confirmButton.active = false;
        }
    }
    
    public void onTradeResult(boolean success, String errorMessage) {
        isConfirming = false;
        
        if (success && errorMessage != null && errorMessage.equals("等待买家确认")) {
            statusMessage = Component.literal(errorMessage);
            statusColor = STATUS_SUCCESS;
        } else if (success) {
            statusMessage = Component.translatable("message.simukraftextra.trade.success");
            statusColor = STATUS_SUCCESS;
            tradeItem = ItemStack.EMPTY;
            amountInput.setValue("");
            verificationCodeInput.setValue("");
            verificationCodeInput.setEditable(false);
            receivedVerificationCode = "";
            confirmButton.active = false;
            hasPendingTradeRequest = false;
            pendingSellerUuid = null;
            pendingItemStack = ItemStack.EMPTY;
            acceptButton.active = false;
        } else {
            statusMessage = errorMessage != null ? Component.literal(errorMessage) : Component.translatable("message.simukraftextra.trade.failed");
            statusColor = STATUS_ERROR;
            confirmButton.active = true;
        }
    }
    
    private void acceptTradeRequest() {
        if (!hasPendingTradeRequest || pendingSellerUuid == null) {
            return;
        }
        
        String amountStr = amountInput.getValue().trim();
        if (amountStr.isEmpty()) {
            statusMessage = Component.translatable("message.simukraftextra.trade.price_required");
            statusColor = STATUS_ERROR;
            return;
        }
        
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            statusMessage = Component.translatable("message.simukraftextra.trade.invalid_amount");
            statusColor = STATUS_ERROR;
            return;
        }
        
        if (amount <= 0) {
            statusMessage = Component.translatable("message.simukraftextra.trade.amount_positive");
            statusColor = STATUS_ERROR;
            return;
        }
        
        isConfirming = true;
        acceptButton.active = false;
        statusMessage = Component.translatable("message.simukraftextra.trade.processing");
        statusColor = TEXT_COLOR;
        
        TradeAcceptPacket.send(pendingSellerUuid, Minecraft.getInstance().player.getUUID(), amount, pendingItemStack, "ACCEPT");
    }
    
    public static void onTradeRequestReceived(TradeRequestNotificationPacket payload) {
        Minecraft mc = Minecraft.getInstance();
        
        pendingTradeRequest = payload;
        
        String itemName = payload.itemStack().getItem().getDefaultInstance().getDisplayName().getString();
        Component message = Component.translatable("message.simukraftextra.trade.prefix").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x55FF55)))
            .append(Component.literal(payload.sellerName()).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFFF00))))
            .append(Component.translatable("message.simukraftextra.trade.request_body"))
            .append(Component.literal(itemName + " x" + payload.itemStack().getCount()).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFAA00))))
            .append(Component.translatable("message.simukraftextra.trade.click_to_view").withStyle(Style.EMPTY
                .withColor(TextColor.fromRgb(0x00AAFF))
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tradeview"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.simukraftextra.trade.click_to_view_hover")))));
        
        if (mc.player != null) {
            mc.player.sendSystemMessage(message);
        }
        
        if (mc.screen instanceof TradeScreen tradeScreen) {
            tradeScreen.hasPendingTradeRequest = true;
            tradeScreen.pendingSellerUuid = payload.sellerUuid();
            tradeScreen.pendingItemStack = payload.itemStack();
            tradeScreen.acceptButton.active = true;
            tradeScreen.amountInput.setValue("");
            tradeScreen.amountInput.setEditable(true);
            tradeScreen.statusMessage = Component.translatable("message.simukraftextra.trade.enter_price", payload.sellerName());
            tradeScreen.statusColor = STATUS_SUCCESS;
        }
    }
    
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int leftPos = (this.width - imageWidth) / 2;
        
        if (mouseX >= leftPos + 10 && mouseX <= leftPos + imageWidth - 160
            && mouseY >= listTop && mouseY <= listBottom) {
            int entryHeight = 32;
            int maxScroll = Math.max(0, playerList.size() * entryHeight - listHeight);
            scrollOffset = (int) Math.max(0, Math.min(maxScroll, scrollOffset - deltaY * entryHeight));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, deltaX, deltaY);
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int leftPos = (this.width - imageWidth) / 2;
            
            int entryHeight = 32;
            int visibleEntries = listHeight / entryHeight;
            int startIndex = scrollOffset / entryHeight;
            int endIndex = Math.min(startIndex + visibleEntries + 1, playerList.size());
            
            int x = leftPos + 12;
            int y = listTop;
            
            for (int i = startIndex; i < endIndex; i++) {
                OnlinePlayersResponsePacket.PlayerInfo info = playerList.get(i);
                int entryTop = y + (i - startIndex) * entryHeight;
                
                if (entryTop > listBottom) break;
                
                if (mouseX >= x && mouseX <= x + listWidth
                    && mouseY >= entryTop && mouseY <= entryTop + entryHeight - 1) {
                    selectedPlayer = info;
                    verificationCodeInput.setEditable(false);
                    verificationCodeInput.setValue("");
                    receivedVerificationCode = "";
                    confirmButton.active = false;
                    statusMessage = Component.translatable("message.simukraftextra.trade.selected_player", info.name());
                    statusColor = TEXT_COLOR;
                    return true;
                }
            }
            
            if (mouseX >= slotX && mouseX <= slotX + slotSize
                && mouseY >= slotY && mouseY <= slotY + slotSize) {
                
                if (!tradeItem.isEmpty()) {
                    tradeItem = ItemStack.EMPTY;
                    statusMessage = Component.translatable("message.simukraftextra.trade.item_cancelled");
                    statusColor = TEXT_COLOR;
                }
                return true;
            }
            
            int inventorySlotIndex = getInventorySlotAt(mouseX, mouseY);
            if (inventorySlotIndex >= 0) {
                ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(inventorySlotIndex);
                if (!stack.isEmpty()) {
                    tradeItem = stack.copy();
                    statusMessage = Component.translatable("message.simukraftextra.trade.selected_item", stack.getDisplayName().getString(), stack.getCount());
                    statusColor = STATUS_SUCCESS;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    private int getInventorySlotAt(double mouseX, double mouseY) {
        int leftPos = (this.width - imageWidth) / 2;
        int startX = leftPos + imageWidth - 10 - 9 * (INVENTORY_SLOT_SIZE + 2) + 2;
        int startY = inventoryTop;
        
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int slotX = startX + col * (INVENTORY_SLOT_SIZE + 2);
                int slotY = startY + row * (INVENTORY_SLOT_SIZE + 2);
                
                if (mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                    && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE) {
                    return row * 9 + col;
                }
            }
        }
        
        int hotbarStartY = startY + 3 * (INVENTORY_SLOT_SIZE + 2) + 4;
        for (int col = 0; col < 9; col++) {
            int slotX = startX + col * (INVENTORY_SLOT_SIZE + 2);
            int slotY = hotbarStartY;
            
            if (mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE) {
                return 27 + col;
            }
        }
        
        return -1;
    }
    
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;
        
        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BG_DARKER);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);
        
        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 36, HEADER_BG);
        Component title = Component.literal(cachedTitleText);
        int titleWidth = font.width(title);
        guiGraphics.drawString(font, title, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 12, TEXT_COLOR, false);
        
        guiGraphics.fill(leftPos + 10, topPos + 50, leftPos + imageWidth - 10, topPos + imageHeight - 50, BG_DARK);
        guiGraphics.renderOutline(leftPos + 10, topPos + 50, imageWidth - 20, imageHeight - 100, BORDER_COLOR);
        
        guiGraphics.fill(leftPos + 10, topPos + 50, leftPos + imageWidth - 160, topPos + imageHeight - 245, BG_DARKER);
        guiGraphics.renderOutline(leftPos + 10, topPos + 50, imageWidth - 160, imageHeight - 295, BORDER_COLOR);
        
        drawPlayerList(guiGraphics, mouseX, mouseY, leftPos, topPos);
        
        drawSelectedPlayer(guiGraphics, leftPos, topPos);
        
        drawItemSlot(guiGraphics, mouseX, mouseY, leftPos, topPos);
        
        guiGraphics.drawString(font, Component.literal(cachedTradeAmountLabelText), leftPos + 10, topPos + imageHeight - 175, TEXT_COLOR_DARK, false);
        
        guiGraphics.drawString(font, Component.literal(cachedVerificationCodeLabelText), leftPos + 10, topPos + imageHeight - 125, TEXT_COLOR_DARK, false);
        
        drawInventory(guiGraphics, mouseX, mouseY, leftPos, topPos);
        
        if (!statusMessage.equals(Component.empty())) {
            guiGraphics.drawString(font, statusMessage, leftPos + imageWidth / 2 - font.width(statusMessage) / 2, 
                topPos + imageHeight - 40, statusColor, false);
        }
    }
    
    private void drawSelectedPlayer(GuiGraphics guiGraphics, int leftPos, int topPos) {
        int infoX = leftPos + 10;
        int infoY = topPos + imageHeight - 230;
        int infoWidth = imageWidth - 20;
        int infoHeight = 24;
        
        guiGraphics.fill(infoX, infoY, infoX + infoWidth, infoY + infoHeight, BG_DARKER);
        guiGraphics.renderOutline(infoX, infoY, infoWidth, infoHeight, BORDER_COLOR);
        
        Component selectedText;
        if (selectedPlayer != null) {
            selectedText = Component.translatable("message.simukraftextra.trade.target_player", selectedPlayer.name());
        } else {
            selectedText = Component.literal(cachedSelectPlayerHintText);
        }
        
        guiGraphics.drawString(font, selectedText, infoX + 4, infoY + 6, selectedPlayer != null ? TEXT_COLOR : TEXT_COLOR_DARK, false);
    }
    
    private void drawItemSlot(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        boolean isMouseOver = mouseX >= slotX && mouseX <= slotX + slotSize
            && mouseY >= slotY && mouseY <= slotY + slotSize;
        
        guiGraphics.fill(slotX, slotY, slotX + slotSize, slotY + slotSize, BG_DARKER);
        guiGraphics.renderOutline(slotX, slotY, slotSize, slotSize, isMouseOver ? SLOT_BORDER_HOVER : SLOT_BORDER);
        
        if (!tradeItem.isEmpty()) {
            guiGraphics.renderItem(tradeItem, slotX + 2, slotY + 2);
            guiGraphics.renderItemDecorations(font, tradeItem, slotX + 2, slotY + 2);
            String countStr = String.valueOf(tradeItem.getCount());
            guiGraphics.drawString(font, countStr, slotX + slotSize - font.width(countStr) - 2, slotY + slotSize - 10, TEXT_COLOR, false);
        } else {
            Component hint = Component.literal(cachedSelectItemHintText);
            guiGraphics.drawString(font, hint, slotX + slotSize / 2 - font.width(hint) / 2, 
                slotY + slotSize / 2 - 4, TEXT_COLOR_DARK, false);
        }
        
        guiGraphics.drawString(font, Component.literal(cachedTradeItemLabelText), slotX, slotY - 14, TEXT_COLOR_DARK, false);
    }
    
    private void drawInventory(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        int startX = leftPos + imageWidth - 10 - 9 * (INVENTORY_SLOT_SIZE + 2) + 2;
        int startY = inventoryTop;
        
        guiGraphics.drawString(font, Component.literal(cachedInventoryText), startX, startY - 12, TEXT_COLOR_DARK, false);
        
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int slotIndex = row * 9 + col;
                int slotX = startX + col * (INVENTORY_SLOT_SIZE + 2);
                int slotY = startY + row * (INVENTORY_SLOT_SIZE + 2);
                
                boolean isMouseOver = mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                    && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE;
                
                guiGraphics.fill(slotX, slotY, slotX + INVENTORY_SLOT_SIZE, slotY + INVENTORY_SLOT_SIZE, BG_DARKER);
                guiGraphics.renderOutline(slotX, slotY, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, isMouseOver ? SLOT_BORDER_HOVER : SLOT_BORDER);
                
                ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(slotIndex);
                if (!stack.isEmpty()) {
                    guiGraphics.renderItem(stack, slotX + 1, slotY + 1);
                    guiGraphics.renderItemDecorations(font, stack, slotX + 1, slotY + 1);
                }
            }
        }
        
        int hotbarStartY = startY + 3 * (INVENTORY_SLOT_SIZE + 2) + 4;
        for (int col = 0; col < 9; col++) {
            int slotIndex = 27 + col;
            int slotX = startX + col * (INVENTORY_SLOT_SIZE + 2);
            int slotY = hotbarStartY;
            
            boolean isMouseOver = mouseX >= slotX && mouseX <= slotX + INVENTORY_SLOT_SIZE
                && mouseY >= slotY && mouseY <= slotY + INVENTORY_SLOT_SIZE;
            
            guiGraphics.fill(slotX, slotY, slotX + INVENTORY_SLOT_SIZE, slotY + INVENTORY_SLOT_SIZE, BG_DARKER);
            guiGraphics.renderOutline(slotX, slotY, INVENTORY_SLOT_SIZE, INVENTORY_SLOT_SIZE, isMouseOver ? SLOT_BORDER_HOVER : SLOT_BORDER);
            
            ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(slotIndex);
            if (!stack.isEmpty()) {
                guiGraphics.renderItem(stack, slotX + 1, slotY + 1);
                guiGraphics.renderItemDecorations(font, stack, slotX + 1, slotY + 1);
            }
        }
    }
    
    private void drawPlayerList(GuiGraphics guiGraphics, int mouseX, int mouseY, int leftPos, int topPos) {
        int entryHeight = 32;
        int visibleEntries = listHeight / entryHeight;
        int startIndex = scrollOffset / entryHeight;
        int endIndex = Math.min(startIndex + visibleEntries + 1, playerList.size());
        
        int x = leftPos + 12;
        int y = listTop;
        
        for (int i = startIndex; i < endIndex; i++) {
            OnlinePlayersResponsePacket.PlayerInfo info = playerList.get(i);
            int entryTop = y + (i - startIndex) * entryHeight;
            
            if (entryTop > listBottom) break;
            
            boolean isMouseOver = mouseX >= x && mouseX <= x + listWidth
                && mouseY >= entryTop && mouseY <= entryTop + entryHeight;
            
            boolean isSelected = selectedPlayer != null && selectedPlayer.uuid().equals(info.uuid());
            
            int bgColor = isSelected ? 0xFF0F3460 : (isMouseOver ? 0x333366 : 0x000000);
            guiGraphics.fill(x, entryTop, x + listWidth, entryTop + entryHeight - 1, bgColor);
            
            if (isSelected) {
                guiGraphics.renderOutline(x, entryTop, listWidth, entryHeight - 1, BORDER_COLOR);
            }
            
            String name = info.name();
            if (name.length() > 20) {
                name = name.substring(0, 17) + "...";
            }
            
            guiGraphics.drawString(font, name, x + 4, entryTop + 8, TEXT_COLOR, false);
        }
        
        if (playerList.size() * entryHeight > listHeight) {
            int scrollbarWidth = 6;
            int scrollbarX = leftPos + imageWidth - 170;
            int scrollbarHeight = (int) ((float) listHeight / (playerList.size() * entryHeight) * listHeight);
            int scrollbarY = listTop + (int) ((float) scrollOffset / (playerList.size() * entryHeight - listHeight) * (listHeight - scrollbarHeight));
            
            guiGraphics.fill(scrollbarX, listTop, scrollbarX + scrollbarWidth, listBottom, 0xFF444444);
            guiGraphics.fill(scrollbarX, scrollbarY, scrollbarX + scrollbarWidth, scrollbarY + scrollbarHeight, 0xFF888888);
        }
        
        if (playerList.isEmpty()) {
            Component emptyText = Component.literal(cachedNoPlayersText);
            guiGraphics.drawString(font, emptyText, x + listWidth / 2 - font.width(emptyText) / 2, listTop + listHeight / 2 - 8, TEXT_COLOR_DARK, false);
        }
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
    }
}