package com.sim.u.kraft.economy.stock;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record StockPositionResponsePacket(List<PositionInfo> positions, List<TradeRecordInfo> history) implements CustomPacketPayload {
    public static final Type<StockPositionResponsePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "stock_position_response"));
    public static final StreamCodec<FriendlyByteBuf, StockPositionResponsePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeInt(packet.positions.size());
            for (PositionInfo pos : packet.positions) {
                buf.writeUtf(pos.symbol());
                buf.writeUtf(pos.name());
                buf.writeInt(pos.quantity());
                buf.writeDouble(pos.avgCost());
                buf.writeDouble(pos.currentPrice());
            }
            buf.writeInt(packet.history.size());
            for (TradeRecordInfo record : packet.history) {
                buf.writeUtf(record.symbol());
                buf.writeUtf(record.type());
                buf.writeInt(record.quantity());
                buf.writeDouble(record.price());
                buf.writeDouble(record.fee());
                buf.writeLong(record.gameDay());
            }
        },
        buf -> {
            int posCount = buf.readInt();
            List<PositionInfo> positions = new ArrayList<>();
            for (int i = 0; i < posCount; i++) {
                positions.add(new PositionInfo(
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readInt(),
                    buf.readDouble(),
                    buf.readDouble()
                ));
            }
            int histCount = buf.readInt();
            List<TradeRecordInfo> history = new ArrayList<>();
            for (int i = 0; i < histCount; i++) {
                history.add(new TradeRecordInfo(
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readInt(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readLong()
                ));
            }
            return new StockPositionResponsePacket(positions, history);
        }
    );

    public record PositionInfo(String symbol, String name, int quantity, double avgCost, double currentPrice) {}
    public record TradeRecordInfo(String symbol, String type, int quantity, double price, double fee, long gameDay) {}

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StockPositionResponsePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (StockScreen.currentScreen != null) {
                StockScreen.currentScreen.updatePosition(packet);
            }
        });
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player) {
        StockSavedData data = StockSavedData.get(player.serverLevel());
        StockSavedData.PlayerStockData playerData = data.getPlayerData(player.getUUID());

        List<PositionInfo> positions = new ArrayList<>();
        for (Map.Entry<String, StockSavedData.Position> entry : playerData.positions.entrySet()) {
            String symbol = entry.getKey();
            StockSavedData.Position pos = entry.getValue();
            StockSavedData.StockData stock = data.stocks.get(symbol);
            if (stock != null) {
                positions.add(new PositionInfo(symbol, stock.name, pos.quantity, pos.avgCost, stock.price));
            }
        }

        List<TradeRecordInfo> history = new ArrayList<>();
        for (StockSavedData.TradeRecord record : playerData.tradeHistory) {
            history.add(new TradeRecordInfo(record.symbol, record.type, record.quantity, record.price, record.fee, record.gameDay));
        }

        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new StockPositionResponsePacket(positions, history));
    }
}