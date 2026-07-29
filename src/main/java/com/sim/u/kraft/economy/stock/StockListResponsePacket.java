package com.sim.u.kraft.economy.stock;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
public record StockListResponsePacket(List<StockInfo> stocks, double marketIndex) implements CustomPacketPayload {
    public static final Type<StockListResponsePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "stock_list_response"));
    public static final StreamCodec<FriendlyByteBuf, StockListResponsePacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeDouble(packet.marketIndex);
            buf.writeInt(packet.stocks.size());
            for (StockInfo info : packet.stocks) {
                buf.writeUtf(info.symbol());
                buf.writeUtf(info.name());
                buf.writeDouble(info.price());
                buf.writeDouble(info.prevPrice());
            }
        },
        buf -> {
            double marketIndex = buf.readDouble();
            int count = buf.readInt();
            List<StockInfo> stocks = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                stocks.add(new StockInfo(
                    buf.readUtf(),
                    buf.readUtf(),
                    buf.readDouble(),
                    buf.readDouble()
                ));
            }
            return new StockListResponsePacket(stocks, marketIndex);
        }
    );

    public record StockInfo(String symbol, String name, double price, double prevPrice) {}

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StockListResponsePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (StockScreen.currentScreen != null) {
                StockScreen.currentScreen.updateStockList(packet);
            }
        });
    }

    public static void sendToClient(net.minecraft.server.level.ServerPlayer player) {
        StockSavedData data = StockSavedData.get(player.serverLevel());
        List<StockInfo> stockList = new ArrayList<>();
        for (StockSavedData.StockData stock : data.stocks.values()) {
            stockList.add(new StockInfo(stock.symbol, stock.name, stock.price, stock.prevPrice));
        }

        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new StockListResponsePacket(stockList, data.marketIndex));
    }
}