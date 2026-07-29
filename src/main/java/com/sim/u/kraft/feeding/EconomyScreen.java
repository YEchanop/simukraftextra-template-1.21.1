package com.sim.u.kraft.feeding;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class EconomyScreen extends Screen {
    
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int BG_DARK = 0xFF1A1A2E;
    private static final int BG_DARKER = 0xFF16213E;
    private static final int HEADER_BG = 0xFF0F3460;
    private static final int BORDER_COLOR = 0xFF3A6AAA;
    
    private Button transferButton;
    private Button tradeButton;
    private Button marketButton;
    private Button loanButton;
    private Button stockButton;
    private Button shopButton;
    private Button backButton;
    
    private String cachedTitleText;
    private String cachedTransferText;
    private String cachedTradeText;
    private String cachedMarketText;
    private String cachedLoanText;
    private String cachedStockText;
    private String cachedShopText;
    private String cachedBackText;
    
    private int imageWidth = 320;
    private int imageHeight = 320;
    
    public EconomyScreen() {
        super(Component.literal("经济系统"));
    }
    
    @Override
    protected void init() {
        super.init();
        cachedTitleText = Component.translatable("screen.simukraftextra.economy.title").getString();
        cachedTransferText = Component.translatable("button.simukraftextra.transfer").getString();
        cachedTradeText = Component.translatable("button.simukraftextra.trade").getString();
        cachedMarketText = Component.translatable("button.simukraftextra.market").getString();
        cachedLoanText = Component.translatable("button.simukraftextra.loan").getString();
        cachedStockText = Component.translatable("button.simukraftextra.stock").getString();
        cachedShopText = Component.translatable("button.simukraftextra.shop").getString();
        cachedBackText = Component.translatable("button.simukraftextra.back").getString();
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;
        
        int buttonWidth = 180;
        int buttonHeight = 30;
        int currentY = topPos + 80;
        
        if (com.sim.u.kraft.extra.Config.ENABLE_TRANSFER.get()) {
            transferButton = Button.builder(Component.literal(cachedTransferText), (btn) -> openTransferScreen())
                    .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, currentY, buttonWidth, buttonHeight).build();
            addRenderableWidget(transferButton);
            currentY += 40;
        }
        
        if (com.sim.u.kraft.extra.Config.ENABLE_ITEM_TRADE.get()) {
            tradeButton = Button.builder(Component.literal(cachedTradeText), (btn) -> openTradeScreen())
                    .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, currentY, buttonWidth, buttonHeight).build();
            addRenderableWidget(tradeButton);
            currentY += 40;
        }
        
        if (com.sim.u.kraft.extra.Config.ENABLE_GLOBAL_MARKET.get()) {
            marketButton = Button.builder(Component.literal(cachedMarketText), (btn) -> openMarketScreen())
                    .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, currentY, buttonWidth, buttonHeight).build();
            addRenderableWidget(marketButton);
            currentY += 40;
        }
        
        if (com.sim.u.kraft.extra.Config.ENABLE_LOAN.get()) {
            loanButton = Button.builder(Component.literal(cachedLoanText), (btn) -> openLoanScreen())
                    .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, currentY, buttonWidth, buttonHeight).build();
            addRenderableWidget(loanButton);
            currentY += 40;
        }
        
        if (com.sim.u.kraft.extra.Config.ENABLE_STOCK_SYSTEM.get()) {
            stockButton = Button.builder(Component.literal(cachedStockText), (btn) -> openStockScreen())
                    .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, currentY, buttonWidth, buttonHeight).build();
            addRenderableWidget(stockButton);
            currentY += 40;
        }
        
        if (com.sim.u.kraft.extra.Config.ENABLE_SHOP_SYSTEM.get()) {
            shopButton = Button.builder(Component.literal(cachedShopText), (btn) -> openShopScreen())
                    .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, currentY, buttonWidth, buttonHeight).build();
            addRenderableWidget(shopButton);
            currentY += 40;
        }
        
        backButton = Button.builder(Component.literal(cachedBackText), (btn) -> closeScreen())
                .bounds(leftPos + imageWidth / 2 - buttonWidth / 2, currentY, buttonWidth, buttonHeight).build();
        addRenderableWidget(backButton);
    }
    
    private void openTransferScreen() {
        Minecraft.getInstance().setScreen(new TransferScreen());
    }
    
    private void openTradeScreen() {
        Minecraft.getInstance().setScreen(new TradeScreen());
    }
    
    private void openMarketScreen() {
        Minecraft.getInstance().setScreen(new com.sim.u.kraft.economy.market.MarketScreen());
    }
    
    private void openLoanScreen() {
        Minecraft.getInstance().setScreen(new LoanScreen());
    }
    
    private void openStockScreen() {
        Minecraft.getInstance().setScreen(new com.sim.u.kraft.economy.stock.StockScreen());
    }
    
    private void openShopScreen() {
        Minecraft.getInstance().setScreen(new com.sim.u.kraft.shop.ShopScreen());
    }
    
    private void closeScreen() {
        Minecraft.getInstance().setScreen(new FeedingScreen());
    }
    
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        
        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;
        
        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BG_DARKER);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);
        
        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 36, HEADER_BG);
        String title = cachedTitleText;
        int titleWidth = font.width(title);
        guiGraphics.drawString(font, title, leftPos + imageWidth / 2 - titleWidth / 2, topPos + 12, TEXT_COLOR, false);
        
        guiGraphics.fill(leftPos + 10, topPos + 50, leftPos + imageWidth - 10, topPos + imageHeight - 50, BG_DARK);
        guiGraphics.renderOutline(leftPos + 10, topPos + 50, imageWidth - 20, imageHeight - 100, BORDER_COLOR);
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
    }
}