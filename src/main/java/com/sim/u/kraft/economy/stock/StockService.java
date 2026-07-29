package com.sim.u.kraft.economy.stock;

import com.sim.u.kraft.feeding.SimuKraftCompat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

public class StockService {
    public static final double FEE_RATE = 0.01;
    public static final int MAX_HISTORY_DAYS = 30;

    private static final String[][] INITIAL_STOCKS = {
            {"MCFT", "Minecraft科技", "100.0", "50.0", "200.0", "0.15"},
            {"BLOCK", "方块矿业", "80.0", "30.0", "150.0", "0.12"},
            {"CRAFT", "锻造工业", "120.0", "60.0", "250.0", "0.18"},
            {"FARM", "农业集团", "60.0", "20.0", "100.0", "0.10"},
            {"NETHER", "下界能源", "150.0", "80.0", "300.0", "0.20"},
            {"END", "末地贸易", "180.0", "100.0", "350.0", "0.22"},
            {"VILLAGE", "村民银行", "90.0", "40.0", "180.0", "0.11"},
            {"RAIL", "铁路运输", "70.0", "35.0", "140.0", "0.13"},
            {"PORTAL", "传送门网络", "130.0", "70.0", "260.0", "0.16"},
            {"POTION", "药水工坊", "110.0", "55.0", "220.0", "0.14"},
            {"ENCHANT", "附魔研究所", "160.0", "90.0", "320.0", "0.19"},
            {"BUILD", "建筑集团", "75.0", "30.0", "150.0", "0.12"},
            {"FISH", "海洋渔业", "55.0", "20.0", "100.0", "0.09"},
            {"FOREST", "林业公司", "65.0", "30.0", "130.0", "0.11"},
            {"REDSTONE", "红石科技", "140.0", "80.0", "280.0", "0.17"}
    };

    public static class TradeResult {
        private final boolean success;
        private final String message;

        public TradeResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean success() {
            return success;
        }

        public String message() {
            return message;
        }
    }

    public static void initializeStocks(ServerLevel level) {
        StockSavedData data = StockSavedData.get(level);
        if (data == null) return;

        if (data.getStocks().isEmpty()) {
            Random random = new Random();
            for (String[] stockInfo : INITIAL_STOCKS) {
                StockSavedData.StockData stock = new StockSavedData.StockData();
                stock.symbol = stockInfo[0];
                stock.name = stockInfo[1];
                stock.price = Double.parseDouble(stockInfo[2]);
                stock.prevPrice = stock.price;
                stock.minPrice = Double.parseDouble(stockInfo[3]);
                stock.maxPrice = Double.parseDouble(stockInfo[4]);
                stock.volatility = Double.parseDouble(stockInfo[5]);
                stock.totalVolume = 1000000;

                for (int i = 0; i < 7; i++) {
                    double histPrice = stock.price * (0.9 + random.nextDouble() * 0.2);
                    stock.priceHistory.add(histPrice);
                }

                data.addStock(stock.symbol, stock);
            }

            data.setMarketIndex(1000.0);
            data.setLastUpdateDay(getCurrentGameDay(level));
        }
    }

    private static final Random priceRandom = new Random();

    public static void updateDailyPrices(ServerLevel level) {
        StockSavedData data = StockSavedData.get(level);
        if (data == null) return;

        long currentDay = getCurrentGameDay(level);
        if (currentDay <= data.getLastUpdateDay()) return;

        priceRandom.setSeed(currentDay);

        double indexChange = (priceRandom.nextDouble() - 0.48) * 0.1;
        double newIndex = data.getMarketIndex() * (1 + indexChange);
        newIndex = Math.max(500.0, Math.min(3000.0, newIndex));

        for (StockSavedData.StockData stock : data.getStocks().values()) {
            stock.prevPrice = stock.price;

            double marketInfluence = indexChange * 0.5;
            double randomChange = (priceRandom.nextDouble() - 0.5) * stock.volatility;
            double totalChange = marketInfluence + randomChange;

            double newPrice = stock.price * (1 + totalChange);
            newPrice = Math.max(stock.minPrice, Math.min(stock.maxPrice, newPrice));
            stock.price = Math.round(newPrice * 100.0) / 100.0;

            stock.priceHistory.add(stock.price);
            if (stock.priceHistory.size() > MAX_HISTORY_DAYS) {
                stock.priceHistory.remove(0);
            }
        }

        data.marketIndex = newIndex;
        data.lastUpdateDay = currentDay;
        data.setDirty();
    }

    public static TradeResult buyStock(ServerPlayer player, String symbol, int quantity) {
        if (quantity <= 0) {
            return new TradeResult(false, "数量必须大于0");
        }

        ServerLevel level = player.serverLevel();
        StockSavedData data = StockSavedData.get(level);
        if (data == null) return new TradeResult(false, "数据加载失败");

        StockSavedData.StockData stock = data.getStocks().get(symbol);
        if (stock == null) {
            return new TradeResult(false, "股票不存在");
        }

        UUID playerId = player.getUUID();
        var cityOpt = SimuKraftCompat.findPlayerCity(level, playerId);
        if (cityOpt.isEmpty()) {
            return new TradeResult(false, "您未加入任何城市");
        }

        UUID cityId = cityOpt.get().cityId();
        if (!SimuKraftCompat.hasMemberPermission(level, cityId, playerId)) {
            return new TradeResult(false, "您没有权限进行交易");
        }

        double totalCost = stock.price * quantity;
        double fee = totalCost * FEE_RATE;
        double totalAmount = totalCost + fee;

        double balance = SimuKraftCompat.getCityBalance(level, cityId);
        if (balance < totalAmount) {
            return new TradeResult(false, "城市资金不足，需要 " + String.format("%.2f", totalAmount));
        }

        boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, cityId, player, totalAmount, "购买股票 " + symbol + " x" + quantity);
        if (!withdrawSuccess) {
            return new TradeResult(false, "扣款失败");
        }

        StockSavedData.PlayerStockData playerData = data.getPlayerData(playerId);
        StockSavedData.Position position = playerData.positions.computeIfAbsent(symbol, k -> new StockSavedData.Position());

        if (position.quantity == 0) {
            position.avgCost = stock.price;
        } else {
            position.avgCost = (position.avgCost * position.quantity + stock.price * quantity) / (position.quantity + quantity);
        }
        position.quantity += quantity;

        StockSavedData.TradeRecord record = new StockSavedData.TradeRecord();
        record.symbol = symbol;
        record.type = "BUY";
        record.quantity = quantity;
        record.price = stock.price;
        record.fee = fee;
        record.gameDay = getCurrentGameDay(level);
        playerData.tradeHistory.add(record);

        data.setDirty();
        return new TradeResult(true, null);
    }

    public static TradeResult sellStock(ServerPlayer player, String symbol, int quantity) {
        if (quantity <= 0) {
            return new TradeResult(false, "数量必须大于0");
        }

        ServerLevel level = player.serverLevel();
        StockSavedData data = StockSavedData.get(level);
        if (data == null) return new TradeResult(false, "数据加载失败");

        StockSavedData.StockData stock = data.getStocks().get(symbol);
        if (stock == null) {
            return new TradeResult(false, "股票不存在");
        }

        UUID playerId = player.getUUID();
        var cityOpt = SimuKraftCompat.findPlayerCity(level, playerId);
        if (cityOpt.isEmpty()) {
            return new TradeResult(false, "您未加入任何城市");
        }

        UUID cityId = cityOpt.get().cityId();
        if (!SimuKraftCompat.hasMemberPermission(level, cityId, playerId)) {
            return new TradeResult(false, "您没有权限进行交易");
        }

        StockSavedData.PlayerStockData playerData = data.getPlayerData(playerId);
        StockSavedData.Position position = playerData.positions.get(symbol);
        if (position == null || position.quantity < quantity) {
            return new TradeResult(false, "持仓不足");
        }

        double totalValue = stock.price * quantity;
        double fee = totalValue * FEE_RATE;
        double netAmount = totalValue - fee;

        boolean depositSuccess = SimuKraftCompat.depositCityFunds(level, cityId, player, netAmount, "卖出股票 " + symbol + " x" + quantity);
        if (!depositSuccess) {
            return new TradeResult(false, "存款失败");
        }

        position.quantity -= quantity;
        if (position.quantity == 0) {
            playerData.positions.remove(symbol);
        }

        StockSavedData.TradeRecord record = new StockSavedData.TradeRecord();
        record.symbol = symbol;
        record.type = "SELL";
        record.quantity = quantity;
        record.price = stock.price;
        record.fee = fee;
        record.gameDay = getCurrentGameDay(level);
        playerData.tradeHistory.add(record);

        data.setDirty();
        return new TradeResult(true, String.format("%.2f", netAmount));
    }

    public static Map<String, StockSavedData.StockData> getAllStocks(ServerLevel level) {
        StockSavedData data = StockSavedData.get(level);
        return data != null ? data.getStocks() : Collections.emptyMap();
    }

    public static StockSavedData.PlayerStockData getPlayerStockData(ServerLevel level, UUID playerId) {
        StockSavedData data = StockSavedData.get(level);
        return data != null ? data.getPlayerData(playerId) : null;
    }

    public static double getMarketIndex(ServerLevel level) {
        StockSavedData data = StockSavedData.get(level);
        return data != null ? data.getMarketIndex() : 1000.0;
    }

    public static long getCurrentGameDay(ServerLevel level) {
        return level.getGameTime() / 24000;
    }

    public static double calculatePositionProfit(StockSavedData.StockData stock, StockSavedData.Position position) {
        if (position == null || position.quantity == 0) return 0;
        return (stock.price - position.avgCost) * position.quantity;
    }

    public static double calculatePositionValue(StockSavedData.StockData stock, StockSavedData.Position position) {
        if (position == null || position.quantity == 0) return 0;
        return stock.price * position.quantity;
    }
}