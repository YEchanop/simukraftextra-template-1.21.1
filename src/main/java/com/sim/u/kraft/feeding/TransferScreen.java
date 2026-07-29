package com.sim.u.kraft.feeding;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransferScreen extends Screen {
    
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int TEXT_COLOR_DARK = 0xAAAAAA;
    private static final int BG_DARK = 0xFF1A1A2E;
    private static final int BG_DARKER = 0xFF16213E;
    private static final int HEADER_BG = 0xFF0F3460;
    private static final int BORDER_COLOR = 0xFF3A6AAA;
    private static final int STATUS_SUCCESS = 0xFF4CAF50;
    private static final int STATUS_ERROR = 0xFFFF4444;
    
    private Button backButton;
    private Button generateCodeButton;
    private Button confirmButton;
    
    private EditBox amountInput;
    private EditBox verificationCodeInput;
    
    private List<OnlinePlayersResponsePacket.PlayerInfo> playerList = new ArrayList<>();
    private OnlinePlayersResponsePacket.PlayerInfo selectedPlayer = null;
    
    private String statusMessage = "";
    private int statusColor = TEXT_COLOR;
    
    private String receivedVerificationCode = "";
    private boolean isGeneratingCode = false;
    private boolean isConfirming = false;
    
    private int scrollOffset = 0;
    private int listTop;
    private int listBottom;
    private int listWidth;
    private int listHeight;
    
    private int imageWidth = 480;
    private int imageHeight = 420;
    
    private final Map<String, String> translationCache = new HashMap<>();
    
    private String cachedTitleText;
    private String cachedAmountLabelText;
    private String cachedVerificationCodeLabelText;
    private String cachedTargetPlayerLabelText;
    private String cachedSelectPlayerHintText;
    private String cachedNoOnlinePlayersText;
    private String cachedBackButtonText;
    private String cachedAmountInputText;
    private String cachedVerificationCodeInputText;
    private String cachedGenerateCodeButtonText;
    private String cachedConfirmButtonText;
    
    public TransferScreen() {
        super(Component.literal("转账"));
    }
    
    @Override
    protected void init() {
        super.init();
        initTranslationCache();
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;
        
        backButton = Button.builder(Component.literal(cachedBackButtonText), (btn) -> openEconomyScreen())
                .bounds(leftPos + 10, topPos + imageHeight - 35, 80, 24).build();
        addRenderableWidget(backButton);
        
        amountInput = new EditBox(font, leftPos + 10, topPos + imageHeight - 130, 180, 20, Component.literal(cachedAmountInputText));
        amountInput.setMaxLength(20);
        addRenderableWidget(amountInput);
        
        verificationCodeInput = new EditBox(font, leftPos + 10, topPos + imageHeight - 80, 180, 20, Component.literal(cachedVerificationCodeInputText));
        verificationCodeInput.setMaxLength(6);
        verificationCodeInput.setEditable(false);
        addRenderableWidget(verificationCodeInput);
        
        generateCodeButton = Button.builder(Component.literal(cachedGenerateCodeButtonText), (btn) -> generateVerificationCode())
                .bounds(leftPos + 200, topPos + imageHeight - 130, 130, 24).build();
        addRenderableWidget(generateCodeButton);
        
        confirmButton = Button.builder(Component.literal(cachedConfirmButtonText), (btn) -> confirmTransfer())
                .bounds(leftPos + 200, topPos + imageHeight - 80, 130, 24).build();
        confirmButton.active = false;
        addRenderableWidget(confirmButton);
        
        listTop = topPos + 54;
        listBottom = topPos + imageHeight - 150;
        listWidth = imageWidth - 24;
        listHeight = listBottom - listTop;
        
        refreshPlayerList();
    }
    
    private void initTranslationCache() {
        cachedTitleText = Component.translatable("gui.transfer.title").getString();
        cachedAmountLabelText = Component.translatable("gui.transfer.amount_label").getString();
        cachedVerificationCodeLabelText = Component.translatable("gui.transfer.verification_code_label").getString();
        cachedTargetPlayerLabelText = Component.translatable("gui.transfer.target_player_label").getString();
        cachedSelectPlayerHintText = Component.translatable("gui.transfer.select_player_hint").getString();
        cachedNoOnlinePlayersText = Component.translatable("gui.transfer.no_online_players").getString();
        cachedBackButtonText = Component.translatable("gui.transfer.back").getString();
        cachedAmountInputText = Component.translatable("gui.transfer.amount").getString();
        cachedVerificationCodeInputText = Component.translatable("gui.transfer.verification_code").getString();
        cachedGenerateCodeButtonText = Component.translatable("gui.transfer.generate_code").getString();
        cachedConfirmButtonText = Component.translatable("gui.transfer.confirm_transfer").getString();
        
        translationCache.put("title", cachedTitleText);
        translationCache.put("amountLabel", cachedAmountLabelText);
        translationCache.put("verificationCodeLabel", cachedVerificationCodeLabelText);
        translationCache.put("targetPlayerLabel", cachedTargetPlayerLabelText);
        translationCache.put("selectPlayerHint", cachedSelectPlayerHintText);
        translationCache.put("noOnlinePlayers", cachedNoOnlinePlayersText);
        translationCache.put("back", cachedBackButtonText);
        translationCache.put("amount", cachedAmountInputText);
        translationCache.put("verificationCode", cachedVerificationCodeInputText);
        translationCache.put("generateCode", cachedGenerateCodeButtonText);
        translationCache.put("confirmTransfer", cachedConfirmButtonText);
    }
    
    private void refreshPlayerList() {
        GetOnlinePlayersPacket.send();
        statusMessage = "正在获取在线玩家...";
        statusColor = TEXT_COLOR;
    }
    
    public void updatePlayerList(List<OnlinePlayersResponsePacket.PlayerInfo> players) {
        this.playerList = new ArrayList<>(players);
        this.scrollOffset = 0;
        this.selectedPlayer = null;
        statusMessage = "在线玩家: " + players.size() + " 人";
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
            statusMessage = "请先选择目标玩家";
            statusColor = STATUS_ERROR;
            return;
        }
        
        String amountStr = amountInput.getValue().trim();
        if (amountStr.isEmpty()) {
            statusMessage = "请输入转账金额";
            statusColor = STATUS_ERROR;
            return;
        }
        
        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            statusMessage = "金额格式不正确";
            statusColor = STATUS_ERROR;
            return;
        }
        
        if (amount <= 0) {
            statusMessage = "金额必须大于0";
            statusColor = STATUS_ERROR;
            return;
        }
        
        isGeneratingCode = true;
        generateCodeButton.active = false;
        statusMessage = "正在生成验证码...";
        statusColor = TEXT_COLOR;
        
        TransferMoneyRequestPacket.send(selectedPlayer.uuid(), amount);
    }
    
    private void confirmTransfer() {
        if (isConfirming) return;
        if (selectedPlayer == null) return;
        
        String amountStr = amountInput.getValue().trim();
        String inputCode = verificationCodeInput.getValue().trim();
        
        if (inputCode.isEmpty()) {
            statusMessage = "请输入验证码";
            statusColor = STATUS_ERROR;
            return;
        }
        
        if (!inputCode.equals(receivedVerificationCode)) {
            statusMessage = "验证码错误";
            statusColor = STATUS_ERROR;
            return;
        }
        
        double amount = Double.parseDouble(amountStr);
        
        isConfirming = true;
        confirmButton.active = false;
        statusMessage = "正在处理转账...";
        statusColor = TEXT_COLOR;
        
        TransferMoneyConfirmPacket.send(selectedPlayer.uuid(), amount, inputCode);
    }
    
    public void onVerificationCodeReceived(String verificationCode, boolean success) {
        isGeneratingCode = false;
        generateCodeButton.active = true;
        
        if (success && verificationCode != null) {
            this.receivedVerificationCode = verificationCode;
            verificationCodeInput.setEditable(true);
            verificationCodeInput.setValue("");
            confirmButton.active = true;
            statusMessage = "验证码: " + verificationCode + " 请输入";
            statusColor = STATUS_SUCCESS;
        } else {
            statusMessage = "生成验证码失败";
            statusColor = STATUS_ERROR;
            verificationCodeInput.setEditable(false);
            confirmButton.active = false;
        }
    }
    
    public void onTransferResult(boolean success, String errorMessage) {
        isConfirming = false;
        
        if (success) {
            statusMessage = "转账成功！";
            statusColor = STATUS_SUCCESS;
            verificationCodeInput.setValue("");
            verificationCodeInput.setEditable(false);
            receivedVerificationCode = "";
            confirmButton.active = false;
        } else {
            statusMessage = errorMessage != null ? errorMessage : "转账失败";
            statusColor = STATUS_ERROR;
            confirmButton.active = true;
        }
    }
    
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY) {
        int leftPos = (this.width - imageWidth) / 2;
        
        if (mouseX >= leftPos + 10 && mouseX <= leftPos + imageWidth - 10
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
                    statusMessage = "已选择: " + info.name();
                    statusColor = TEXT_COLOR;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;
        
        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BG_DARKER);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);
        
        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 36, HEADER_BG);
        int titleWidth = font.width(cachedTitleText);
        guiGraphics.drawString(font, cachedTitleText, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 12, TEXT_COLOR, false);
        
        guiGraphics.fill(leftPos + 10, topPos + 50, leftPos + imageWidth - 10, topPos + imageHeight - 50, BG_DARK);
        guiGraphics.renderOutline(leftPos + 10, topPos + 50, imageWidth - 20, imageHeight - 100, BORDER_COLOR);
        
        drawPlayerList(guiGraphics, mouseX, mouseY, leftPos, topPos);
        
        drawSelectedPlayer(guiGraphics, leftPos, topPos);
        
        guiGraphics.drawString(font, cachedAmountLabelText, leftPos + 10, topPos + imageHeight - 145, TEXT_COLOR_DARK, false);
        
        guiGraphics.drawString(font, cachedVerificationCodeLabelText, leftPos + 10, topPos + imageHeight - 95, TEXT_COLOR_DARK, false);
        
        if (!statusMessage.isEmpty()) {
            guiGraphics.drawString(font, statusMessage, leftPos + imageWidth / 2 - font.width(statusMessage) / 2, 
                topPos + imageHeight - 40, statusColor, false);
        }
    }
    
    private void drawSelectedPlayer(GuiGraphics guiGraphics, int leftPos, int topPos) {
        int infoX = leftPos + 10;
        int infoY = topPos + imageHeight - 165;
        int infoWidth = imageWidth - 20;
        int infoHeight = 24;
        
        guiGraphics.fill(infoX, infoY, infoX + infoWidth, infoY + infoHeight, BG_DARKER);
        guiGraphics.renderOutline(infoX, infoY, infoWidth, infoHeight, BORDER_COLOR);
        
        String selectedText;
        if (selectedPlayer != null) {
            selectedText = cachedTargetPlayerLabelText + selectedPlayer.name();
        } else {
            selectedText = cachedSelectPlayerHintText;
        }
        
        guiGraphics.drawString(font, selectedText, infoX + 4, infoY + 6, selectedPlayer != null ? TEXT_COLOR : TEXT_COLOR_DARK, false);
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
            int scrollbarX = leftPos + imageWidth - 16;
            int scrollbarHeight = (int) ((float) listHeight / (playerList.size() * entryHeight) * listHeight);
            int scrollbarY = listTop + (int) ((float) scrollOffset / (playerList.size() * entryHeight - listHeight) * (listHeight - scrollbarHeight));
            
            guiGraphics.fill(scrollbarX, listTop, scrollbarX + scrollbarWidth, listBottom, 0xFF444444);
            guiGraphics.fill(scrollbarX, scrollbarY, scrollbarX + scrollbarWidth, scrollbarY + scrollbarHeight, 0xFF888888);
        }
        
        if (playerList.isEmpty()) {
            guiGraphics.drawString(font, cachedNoOnlinePlayersText, x + listWidth / 2 - font.width(cachedNoOnlinePlayersText) / 2, listTop + listHeight / 2 - 8, TEXT_COLOR_DARK, false);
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