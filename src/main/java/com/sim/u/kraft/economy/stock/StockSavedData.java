package com.sim.u.kraft.economy.stock;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class StockSavedData extends SavedData {
    private static final String DATA_NAME = SimUKraftExtra.MODID + "_stock_data";
    private static final SavedData.Factory<StockSavedData> FACTORY = new SavedData.Factory<>(StockSavedData::create, StockSavedData::load);

    final Map<String, StockData> stocks = new HashMap<>();
    final Map<UUID, PlayerStockData> playerStocks = new HashMap<>();
    double marketIndex = 1000.0;
    long lastUpdateDay = 0;

    public static StockSavedData create() {
        return new StockSavedData();
    }

    public static StockSavedData load(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        StockSavedData data = new StockSavedData();
        data.load(tag);
        return data;
    }

    private void load(CompoundTag tag) {
        stocks.clear();
        playerStocks.clear();

        if (tag.contains("stocks")) {
            CompoundTag stocksTag = tag.getCompound("stocks");
            for (String key : stocksTag.getAllKeys()) {
                StockData stock = new StockData();
                stock.deserializeNBT(stocksTag.getCompound(key));
                stocks.put(key, stock);
            }
        }

        if (tag.contains("playerStocks")) {
            CompoundTag playerTag = tag.getCompound("playerStocks");
            for (String uuidStr : playerTag.getAllKeys()) {
                PlayerStockData playerData = new PlayerStockData();
                playerData.deserializeNBT(playerTag.getCompound(uuidStr));
                playerStocks.put(UUID.fromString(uuidStr), playerData);
            }
        }

        marketIndex = tag.getDouble("marketIndex");
        lastUpdateDay = tag.getLong("lastUpdateDay");
    }

    public StockSavedData() {
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag stocksTag = new CompoundTag();
        for (Map.Entry<String, StockData> entry : stocks.entrySet()) {
            stocksTag.put(entry.getKey(), entry.getValue().serializeNBT());
        }
        tag.put("stocks", stocksTag);

        CompoundTag playerTag = new CompoundTag();
        for (Map.Entry<UUID, PlayerStockData> entry : playerStocks.entrySet()) {
            playerTag.put(entry.getKey().toString(), entry.getValue().serializeNBT());
        }
        tag.put("playerStocks", playerTag);

        tag.putDouble("marketIndex", marketIndex);
        tag.putLong("lastUpdateDay", lastUpdateDay);

        return tag;
    }

    public static StockSavedData get(net.minecraft.server.level.ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public Map<String, StockData> getStocks() {
        return stocks;
    }

    public PlayerStockData getPlayerData(UUID playerId) {
        return playerStocks.computeIfAbsent(playerId, k -> new PlayerStockData());
    }

    public double getMarketIndex() {
        return marketIndex;
    }

    public void setMarketIndex(double marketIndex) {
        this.marketIndex = marketIndex;
        setDirty();
    }

    public long getLastUpdateDay() {
        return lastUpdateDay;
    }

    public void setLastUpdateDay(long lastUpdateDay) {
        this.lastUpdateDay = lastUpdateDay;
        setDirty();
    }

    public void addStock(String symbol, StockData stock) {
        stocks.put(symbol, stock);
        setDirty();
    }

    public void removeStock(String symbol) {
        stocks.remove(symbol);
        setDirty();
    }

    public static class StockData {
        public String name;
        public String symbol;
        public double price;
        public double prevPrice;
        public double minPrice;
        public double maxPrice;
        public double volatility;
        public List<Double> priceHistory = new ArrayList<>();
        public int totalVolume;

        public CompoundTag serializeNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putString("name", name);
            tag.putString("symbol", symbol);
            tag.putDouble("price", price);
            tag.putDouble("prevPrice", prevPrice);
            tag.putDouble("minPrice", minPrice);
            tag.putDouble("maxPrice", maxPrice);
            tag.putDouble("volatility", volatility);
            tag.putInt("totalVolume", totalVolume);

            ListTag historyTag = new ListTag();
            for (Double price : priceHistory) {
                historyTag.add(StringTag.valueOf(String.valueOf(price)));
            }
            tag.put("priceHistory", historyTag);

            return tag;
        }

        public void deserializeNBT(CompoundTag tag) {
            name = tag.getString("name");
            symbol = tag.getString("symbol");
            price = tag.getDouble("price");
            prevPrice = tag.getDouble("prevPrice");
            minPrice = tag.getDouble("minPrice");
            maxPrice = tag.getDouble("maxPrice");
            volatility = tag.getDouble("volatility");
            totalVolume = tag.getInt("totalVolume");

            priceHistory.clear();
            ListTag historyTag = tag.getList("priceHistory", Tag.TAG_STRING);
            for (Tag t : historyTag) {
                priceHistory.add(Double.parseDouble(t.getAsString()));
            }
        }
    }

    public static class PlayerStockData {
        public Map<String, Position> positions = new HashMap<>();
        public List<TradeRecord> tradeHistory = new ArrayList<>();

        public CompoundTag serializeNBT() {
            CompoundTag tag = new CompoundTag();

            CompoundTag positionsTag = new CompoundTag();
            for (Map.Entry<String, Position> entry : positions.entrySet()) {
                positionsTag.put(entry.getKey(), entry.getValue().serializeNBT());
            }
            tag.put("positions", positionsTag);

            ListTag historyTag = new ListTag();
            for (TradeRecord record : tradeHistory) {
                historyTag.add(record.serializeNBT());
            }
            tag.put("tradeHistory", historyTag);

            return tag;
        }

        public void deserializeNBT(CompoundTag tag) {
            positions.clear();
            CompoundTag positionsTag = tag.getCompound("positions");
            for (String key : positionsTag.getAllKeys()) {
                Position pos = new Position();
                pos.deserializeNBT(positionsTag.getCompound(key));
                positions.put(key, pos);
            }

            tradeHistory.clear();
            ListTag historyTag = tag.getList("tradeHistory", Tag.TAG_COMPOUND);
            for (Tag t : historyTag) {
                TradeRecord record = new TradeRecord();
                record.deserializeNBT((CompoundTag) t);
                tradeHistory.add(record);
            }
        }
    }

    public static class Position {
        public int quantity;
        public double avgCost;

        public CompoundTag serializeNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("quantity", quantity);
            tag.putDouble("avgCost", avgCost);
            return tag;
        }

        public void deserializeNBT(CompoundTag tag) {
            quantity = tag.getInt("quantity");
            avgCost = tag.getDouble("avgCost");
        }
    }

    public static class TradeRecord {
        public String symbol;
        public String type;
        public int quantity;
        public double price;
        public double fee;
        public long gameDay;

        public CompoundTag serializeNBT() {
            CompoundTag tag = new CompoundTag();
            tag.putString("symbol", symbol);
            tag.putString("type", type);
            tag.putInt("quantity", quantity);
            tag.putDouble("price", price);
            tag.putDouble("fee", fee);
            tag.putLong("gameDay", gameDay);
            return tag;
        }

        public void deserializeNBT(CompoundTag tag) {
            symbol = tag.getString("symbol");
            type = tag.getString("type");
            quantity = tag.getInt("quantity");
            price = tag.getDouble("price");
            fee = tag.getDouble("fee");
            gameDay = tag.getLong("gameDay");
        }
    }
}