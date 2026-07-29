package com.sim.u.kraft.economy.stock;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SellStockPacket(String symbol, int quantity) implements CustomPacketPayload {
    public static final Type<SellStockPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(SimUKraftExtra.MODID, "sell_stock"));
    public static final StreamCodec<FriendlyByteBuf, SellStockPacket> STREAM_CODEC = StreamCodec.of(
        (buf, packet) -> {
            buf.writeUtf(packet.symbol());
            buf.writeInt(packet.quantity());
        },
        buf -> new SellStockPacket(buf.readUtf(), buf.readInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SellStockPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (player == null) return;

            StockService.TradeResult result = StockService.sellStock(player, packet.symbol(), packet.quantity());
            StockTradeResultPacket.sendToClient(player, result.success(), result.message(), false);
        });
    }

    public static void send(String symbol, int quantity) {
        net.minecraft.client.Minecraft.getInstance().getConnection().send(new SellStockPacket(symbol, quantity));
    }
}