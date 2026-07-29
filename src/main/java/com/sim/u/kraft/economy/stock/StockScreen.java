package com.sim.u.kraft.economy.stock;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class StockScreen extends Screen {
    public static StockScreen currentScreen = null;

    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int TEXT_COLOR_GREEN = 0x66FF66;
    private static final int TEXT_COLOR_RED = 0xFF6666;
    private static final int BG_DARK = 0xFF1A1A2E;
    private static final int BG_DARKER = 0xFF16213E;
    private static final int HEADER_BG = 0xFF0F3460;
    private static final int BORDER_COLOR = 0xFF3A6AAA;

    private Button backButton;
    private Button buyButton;
    private Button sellButton;
    private Button refreshButton;
    private Button positionButton;
    private Button historyButton;
    private EditBox quantityInput;

    private List<StockListResponsePacket.StockInfo> stocks = new ArrayList<>();
    private List<StockPositionResponsePacket.PositionInfo> positions = new ArrayList<>();
    private List<StockPositionResponsePacket.TradeRecordInfo> tradeHistory = new ArrayList<>();

    private String selectedSymbol = "";
    private String selectedStockName = "";
    private double selectedPrice = 0;

    private String message = "";
    private boolean messageSuccess = false;

    private boolean showPosition = false;

    private int imageWidth = 500;
    private int imageHeight = 380;

    public StockScreen() {
        super(Component.translatable("screen.simukraftextra.stock"));
    }

    @Override
    protected void init() {
        super.init();
        currentScreen = this;

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;
        backButton = Button.builder(Component.translatable("button.simukraftextra.back"), (btn) -> openEconomyScreen())
                .bounds(leftPos, topPos + 8, 60, 20).build();
        addRenderableWidget(backButton);

        refreshButton = Button.builder(Component.translatable("button.simukraftextra.refresh"), (btn) -> refreshStocks())
                .bounds(leftPos + imageWidth - 70, topPos + 8, 60, 20).build();
        addRenderableWidget(refreshButton);

        positionButton = Button.builder(Component.translatable("button.simukraftextra.stock.position"), (btn) -> togglePosition())
                .bounds(leftPos + imageWidth - 200, topPos + 8, 60, 20).build();
        addRenderableWidget(positionButton);

        historyButton = Button.builder(Component.translatable("button.simukraftextra.stock.history"), (btn) -> showHistory())
                .bounds(leftPos + imageWidth - 130, topPos + 8, 60, 20).build();
        addRenderableWidget(historyButton);

        quantityInput = new EditBox(font, leftPos + imageWidth - 140, topPos + 320, 60, 20, Component.translatable("screen.simukraftextra.amount"));
        quantityInput.setMaxLength(10);
        addRenderableWidget(quantityInput);

        buyButton = Button.builder(Component.translatable("button.simukraftextra.stock.buy"), (btn) -> buyStock())
                .bounds(leftPos + imageWidth - 70, topPos + 320, 60, 20).build();
        addRenderableWidget(buyButton);

        sellButton = Button.builder(Component.translatable("button.simukraftextra.stock.sell"), (btn) -> sellStock())
                .bounds(leftPos + imageWidth - 70, topPos + 345, 60, 20).build();
        addRenderableWidget(sellButton);

        GetStockListPacket.send();

        cachedTitle = Component.translatable("screen.simukraftextra.stock").getString();
        cachedTitleWidth = font.width(cachedTitle);
        cachedHeaderCode = Component.translatable("message.simukraftextra.stock.code").getString();
        cachedHeaderName = Component.translatable("message.simukraftextra.stock.name").getString();
        cachedHeaderPrice = Component.translatable("message.simukraftextra.stock.price").getString();
        cachedHeaderChange = Component.translatable("message.simukraftextra.stock.change").getString();
        cachedHeaderPercent = Component.translatable("message.simukraftextra.stock.percent").getString();
        cachedLoadingText = Component.translatable("message.simukraftextra.stock.loading").getString();
        cachedNoPositionText = Component.translatable("message.simukraftextra.stock.no_position").getString();
        cachedPositionStock = Component.translatable("message.simukraftextra.stock.position_stock").getString();
        cachedPositionQty = Component.translatable("message.simukraftextra.stock.position_qty").getString();
        cachedPositionCost = Component.translatable("message.simukraftextra.stock.position_cost").getString();
        cachedPositionCurrent = Component.translatable("message.simukraftextra.stock.position_current").getString();
        cachedPositionValue = Component.translatable("message.simukraftextra.stock.position_value").getString();
        cachedPositionProfit = Component.translatable("message.simukraftextra.stock.position_profit").getString();
        cachedTradeHistoryTitle = Component.translatable("message.simukraftextra.stock.trade_history_title").getString();
        cachedNoHistoryText = Component.translatable("message.simukraftextra.stock.no_history").getString();
        cachedMarketIndexPrefix = Component.translatable("message.simukraftextra.stock.market_index").getString();
        cachedStockDetailPrefix = Component.translatable("message.simukraftextra.stock.detail_prefix").getString();
        cachedStockDetailSymbolPrefix = Component.translatable("message.simukraftextra.stock.detail_symbol").getString();
        cachedStockDetailPricePrefix = Component.translatable("message.simukraftextra.stock.detail_price").getString();
        cachedStockDetailFeePrefix = Component.translatable("message.simukraftextra.stock.detail_fee").getString();
    }

    @Override
    public void removed() {
        super.removed();
        currentScreen = null;
    }

    private void refreshStocks() {
        message = "";
        GetStockListPacket.send();
    }

    private void togglePosition() {
        showPosition = !showPosition;
        if (showPosition) {
            GetStockPositionPacket.send();
        }
        message = "";
    }

    private void showHistory() {
        showPosition = true;
        GetStockPositionPacket.send();
        message = "";
    }

    private void buyStock() {
        if (selectedSymbol.isEmpty()) {
            message = "请先选择股票";
            messageSuccess = false;
            return;
        }

        String qtyStr = quantityInput.getValue().trim();
        if (qtyStr.isEmpty()) {
            message = "请输入数量";
            messageSuccess = false;
            return;
        }

        try {
            int quantity = Integer.parseInt(qtyStr);
            if (quantity <= 0) {
                message = "数量必须大于0";
                messageSuccess = false;
                return;
            }
            BuyStockPacket.send(selectedSymbol, quantity);
            message = "";
        } catch (NumberFormatException e) {
            message = "请输入有效数量";
            messageSuccess = false;
        }
    }

    private void sellStock() {
        if (selectedSymbol.isEmpty()) {
            message = "请先选择股票";
            messageSuccess = false;
            return;
        }

        String qtyStr = quantityInput.getValue().trim();
        if (qtyStr.isEmpty()) {
            message = "请输入数量";
            messageSuccess = false;
            return;
        }

        try {
            int quantity = Integer.parseInt(qtyStr);
            if (quantity <= 0) {
                message = "数量必须大于0";
                messageSuccess = false;
                return;
            }
            SellStockPacket.send(selectedSymbol, quantity);
            message = "";
        } catch (NumberFormatException e) {
            message = "请输入有效数量";
            messageSuccess = false;
        }
    }

    private void openEconomyScreen() {
        Minecraft.getInstance().setScreen(new com.sim.u.kraft.feeding.EconomyScreen());
    }

    public void updateStockList(StockListResponsePacket packet) {
        this.stocks = packet.stocks();
        this.marketIndex = packet.marketIndex();
        if (!stocks.isEmpty() && selectedSymbol.isEmpty()) {
            selectStock(stocks.get(0));
        }
    }

    public void updatePosition(StockPositionResponsePacket packet) {
        this.positions = packet.positions();
        this.tradeHistory = packet.history();
    }

    public void handleTradeResult(StockTradeResultPacket packet) {
        if (packet.success()) {
            messageSuccess = true;
            message = packet.isBuy() ? "买入成功！" : "卖出成功！" + packet.message();
            refreshStocks();
            if (showPosition) {
                GetStockPositionPacket.send();
            }
        } else {
            messageSuccess = false;
            message = packet.message();
        }
    }

    private void selectStock(StockListResponsePacket.StockInfo stock) {
        selectedSymbol = stock.symbol();
        selectedStockName = stock.name();
        selectedPrice = stock.price();
        quantityInput.setValue("1");
    }

    private double marketIndex = 1000.0;

    private String cachedTitle;
    private String cachedHeaderCode;
    private String cachedHeaderName;
    private String cachedHeaderPrice;
    private String cachedHeaderChange;
    private String cachedHeaderPercent;
    private String cachedLoadingText;
    private String cachedNoPositionText;
    private String cachedPositionStock;
    private String cachedPositionQty;
    private String cachedPositionCost;
    private String cachedPositionCurrent;
    private String cachedPositionValue;
    private String cachedPositionProfit;
    private String cachedTradeHistoryTitle;
    private String cachedNoHistoryText;
    private String cachedMarketIndexPrefix;
    private String cachedStockDetailPrefix;
    private String cachedStockDetailSymbolPrefix;
    private String cachedStockDetailPricePrefix;
    private String cachedStockDetailFeePrefix;

    private int cachedTitleWidth;
    private int cachedMessageWidth;

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);

        int leftPos = (this.width - imageWidth) / 2;
        int topPos = (this.height - imageHeight) / 2;

        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BG_DARKER);
        guiGraphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER_COLOR);

        guiGraphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 36, HEADER_BG);
        guiGraphics.drawString(font, cachedTitle, leftPos + imageWidth / 2 - cachedTitleWidth / 2, topPos + 12, TEXT_COLOR, false);

        guiGraphics.fill(leftPos + 10, topPos + 40, leftPos + imageWidth - 10, topPos + imageHeight - 50, BG_DARK);
        guiGraphics.renderOutline(leftPos + 10, topPos + 40, imageWidth - 20, imageHeight - 90, BORDER_COLOR);

        if (showPosition) {
            renderPositionTab(guiGraphics, leftPos, topPos);
        } else {
            renderStockList(guiGraphics, leftPos, topPos);
            renderStockDetail(guiGraphics, leftPos, topPos);
        }

        if (!message.isEmpty()) {
            int msgColor = messageSuccess ? TEXT_COLOR_GREEN : TEXT_COLOR_RED;
            if (cachedMessageWidth == 0) {
                cachedMessageWidth = font.width(message);
            }
            guiGraphics.drawString(font, message, leftPos + imageWidth / 2 - cachedMessageWidth / 2, topPos + imageHeight - 55, msgColor, false);
        } else {
            cachedMessageWidth = 0;
        }
    }

    private final StringBuilder stockPriceBuilder = new StringBuilder(32);
    private final StringBuilder changeBuilder = new StringBuilder(16);
    private final StringBuilder percentBuilder = new StringBuilder(16);
    private final StringBuilder detailBuilder = new StringBuilder(128);

    private void renderStockList(GuiGraphics guiGraphics, int leftPos, int topPos) {
        stockPriceBuilder.setLength(0);
        stockPriceBuilder.append(cachedMarketIndexPrefix).append(String.format("%.2f", marketIndex));
        guiGraphics.drawString(font, stockPriceBuilder.toString(), leftPos + 20, topPos + 48, TEXT_COLOR, false);

        int headerY = topPos + 65;
        guiGraphics.drawString(font, cachedHeaderCode, leftPos + 20, headerY, TEXT_COLOR, false);
        guiGraphics.drawString(font, cachedHeaderName, leftPos + 80, headerY, TEXT_COLOR, false);
        guiGraphics.drawString(font, cachedHeaderPrice, leftPos + 200, headerY, TEXT_COLOR, false);
        guiGraphics.drawString(font, cachedHeaderChange, leftPos + 280, headerY, TEXT_COLOR, false);
        guiGraphics.drawString(font, cachedHeaderPercent, leftPos + 360, headerY, TEXT_COLOR, false);

        int lineY = topPos + 85;
        int maxLines = 10;
        int displayedStocks = Math.min(stocks.size(), maxLines);

        for (int i = 0; i < displayedStocks; i++) {
            StockListResponsePacket.StockInfo stock = stocks.get(i);
            double change = stock.price() - stock.prevPrice();
            double changePercent = stock.prevPrice() > 0 ? (change / stock.prevPrice()) * 100 : 0;
            int color = change >= 0 ? TEXT_COLOR_GREEN : TEXT_COLOR_RED;

            boolean isSelected = selectedSymbol.equals(stock.symbol());
            if (isSelected) {
                guiGraphics.fill(leftPos + 15, lineY - 3, leftPos + imageWidth - 250, lineY + 12, 0x333A6AAA);
            }

            guiGraphics.drawString(font, stock.symbol(), leftPos + 20, lineY, isSelected ? TEXT_COLOR_GREEN : TEXT_COLOR, false);
            guiGraphics.drawString(font, stock.name(), leftPos + 80, lineY, TEXT_COLOR, false);

            stockPriceBuilder.setLength(0);
            stockPriceBuilder.append(String.format("%.2f", stock.price()));
            guiGraphics.drawString(font, stockPriceBuilder.toString(), leftPos + 200, lineY, TEXT_COLOR, false);

            changeBuilder.setLength(0);
            changeBuilder.append(change >= 0 ? "+" : "").append(String.format("%.2f", change));
            guiGraphics.drawString(font, changeBuilder.toString(), leftPos + 280, lineY, color, false);

            percentBuilder.setLength(0);
            percentBuilder.append(changePercent >= 0 ? "+" : "").append(String.format("%.2f%%", changePercent));
            guiGraphics.drawString(font, percentBuilder.toString(), leftPos + 360, lineY, color, false);

            lineY += 18;
        }

        if (stocks.isEmpty()) {
            guiGraphics.drawString(font, cachedLoadingText, leftPos + imageWidth / 2 - font.width(cachedLoadingText) / 2, topPos + 100, TEXT_COLOR, false);
        }
    }

    private void renderStockDetail(GuiGraphics guiGraphics, int leftPos, int topPos) {
        if (!selectedSymbol.isEmpty()) {
            guiGraphics.fill(leftPos + 10, topPos + imageHeight - 50, leftPos + imageWidth - 10, topPos + imageHeight - 15, BG_DARKER);
            guiGraphics.renderOutline(leftPos + 10, topPos + imageHeight - 50, imageWidth - 20, 35, BORDER_COLOR);

            detailBuilder.setLength(0);
            detailBuilder.append(cachedStockDetailPrefix).append(selectedStockName)
                    .append(cachedStockDetailSymbolPrefix).append(selectedSymbol)
                    .append(cachedStockDetailPricePrefix).append(String.format("%.2f", selectedPrice))
                    .append(cachedStockDetailFeePrefix).append((StockService.FEE_RATE * 100)).append("%");
            guiGraphics.drawString(font, detailBuilder.toString(), leftPos + 15, topPos + imageHeight - 30, TEXT_COLOR, false);
        }
    }

    private void renderPositionTab(GuiGraphics guiGraphics, int leftPos, int topPos) {
        int lineY = topPos + 55;

        if (positions.isEmpty()) {
            guiGraphics.drawString(font, cachedNoPositionText, leftPos + imageWidth / 2 - font.width(cachedNoPositionText) / 2, lineY, TEXT_COLOR, false);
        } else {
            guiGraphics.drawString(font, cachedPositionStock, leftPos + 20, lineY, TEXT_COLOR, false);
            guiGraphics.drawString(font, cachedPositionQty, leftPos + 120, lineY, TEXT_COLOR, false);
            guiGraphics.drawString(font, cachedPositionCost, leftPos + 180, lineY, TEXT_COLOR, false);
            guiGraphics.drawString(font, cachedPositionCurrent, leftPos + 250, lineY, TEXT_COLOR, false);
            guiGraphics.drawString(font, cachedPositionValue, leftPos + 320, lineY, TEXT_COLOR, false);
            guiGraphics.drawString(font, cachedPositionProfit, leftPos + 400, lineY, TEXT_COLOR, false);

            lineY += 20;
            for (StockPositionResponsePacket.PositionInfo pos : positions) {
                double value = pos.currentPrice() * pos.quantity();
                double cost = pos.avgCost() * pos.quantity();
                double profit = value - cost;
                int profitColor = profit >= 0 ? TEXT_COLOR_GREEN : TEXT_COLOR_RED;

                detailBuilder.setLength(0);
                detailBuilder.append(pos.symbol()).append(" ").append(pos.name());
                guiGraphics.drawString(font, detailBuilder.toString(), leftPos + 20, lineY, TEXT_COLOR, false);

                guiGraphics.drawString(font, String.valueOf(pos.quantity()), leftPos + 120, lineY, TEXT_COLOR, false);

                stockPriceBuilder.setLength(0);
                stockPriceBuilder.append(String.format("%.2f", pos.avgCost()));
                guiGraphics.drawString(font, stockPriceBuilder.toString(), leftPos + 180, lineY, TEXT_COLOR, false);

                stockPriceBuilder.setLength(0);
                stockPriceBuilder.append(String.format("%.2f", pos.currentPrice()));
                guiGraphics.drawString(font, stockPriceBuilder.toString(), leftPos + 250, lineY, TEXT_COLOR, false);

                stockPriceBuilder.setLength(0);
                stockPriceBuilder.append(String.format("%.2f", value));
                guiGraphics.drawString(font, stockPriceBuilder.toString(), leftPos + 320, lineY, TEXT_COLOR, false);

                changeBuilder.setLength(0);
                changeBuilder.append(profit >= 0 ? "+" : "").append(String.format("%.2f", profit));
                guiGraphics.drawString(font, changeBuilder.toString(), leftPos + 400, lineY, profitColor, false);

                lineY += 18;
            }
        }

        lineY += 20;
        guiGraphics.drawString(font, cachedTradeHistoryTitle, leftPos + 20, lineY, TEXT_COLOR, false);
        lineY += 20;

        if (tradeHistory.isEmpty()) {
            guiGraphics.drawString(font, cachedNoHistoryText, leftPos + 20, lineY, TEXT_COLOR, false);
        } else {
            int displayedHistory = Math.min(tradeHistory.size(), 8);
            for (int i = 0; i < displayedHistory; i++) {
                StockPositionResponsePacket.TradeRecordInfo record = tradeHistory.get(tradeHistory.size() - 1 - i);
                int typeColor = "BUY".equals(record.type()) ? TEXT_COLOR_GREEN : TEXT_COLOR_RED;

                detailBuilder.setLength(0);
                detailBuilder.append(record.type()).append(" ").append(record.symbol());
                guiGraphics.drawString(font, detailBuilder.toString(), leftPos + 20, lineY, typeColor, false);

                changeBuilder.setLength(0);
                changeBuilder.append("x").append(record.quantity());
                guiGraphics.drawString(font, changeBuilder.toString(), leftPos + 120, lineY, TEXT_COLOR, false);
                stockPriceBuilder.setLength(0);
                stockPriceBuilder.append("@").append(String.format("%.2f", record.price()));
                guiGraphics.drawString(font, stockPriceBuilder.toString(), leftPos + 180, lineY, TEXT_COLOR, false);

                detailBuilder.setLength(0);
                detailBuilder.append("手续费: ").append(String.format("%.2f", record.fee()));
                guiGraphics.drawString(font, detailBuilder.toString(), leftPos + 280, lineY, TEXT_COLOR, false);

                changeBuilder.setLength(0);
                changeBuilder.append("第").append(record.gameDay()).append("天");
                guiGraphics.drawString(font, changeBuilder.toString(), leftPos + 400, lineY, TEXT_COLOR, false);

                lineY += 16;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int topPos = (this.height - imageHeight) / 2;

            if (!showPosition) {
                int lineY = topPos + 85;
                int maxLines = Math.min(stocks.size(), 10);

                for (int i = 0; i < maxLines; i++) {
                    if (mouseY >= lineY - 3 && mouseY <= lineY + 12) {
                        selectStock(stocks.get(i));
                        return true;
                    }
                    lineY += 18;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
    }
}